package fr.rctarascon.platform.identity;

import fr.rctarascon.platform.members.api.MemberAccess;
import fr.rctarascon.platform.audit.api.AuditTrail;
import fr.rctarascon.platform.notifications.api.OutboxPublisher;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.InvalidRequestException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdministrativeRolesService {
    private final AccountRolesRepository roles;
    private final UserAccountRepository accounts;
    private final MemberAccess members;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final AuditTrail audit;
    private final OutboxPublisher outbox;

    AdministrativeRolesService(AccountRolesRepository roles, UserAccountRepository accounts,
            MemberAccess members, PasswordEncoder passwords, Clock clock, AuditTrail audit, OutboxPublisher outbox) {
        this.roles = roles;
        this.accounts = accounts;
        this.members = members;
        this.passwords = passwords;
        this.clock = clock;
        this.audit = audit;
        this.outbox = outbox;
    }

    @Transactional(readOnly = true)
    public AccountAccess inspect(UUID actorId, UUID targetId) {
        var actor = account(actorId);
        if (!eligible(actor) || !roles.administrativeRoles(actorId).contains("DIRECTOR")) {
            throw new AccessDeniedException("Administrative action denied.");
        }
        var target = account(targetId);
        return new AccountAccess(target.id(), target.email(), target.enabled(), eligible(target),
                roles.administrativeRoles(targetId));
    }

    public record AccountAccess(UUID accountId, String email, boolean enabled, boolean eligible,
                                java.util.List<String> roles) {}

    @Transactional
    public void replace(UUID actorId, UUID targetId, Set<String> requested, String password) {
        if (requested == null || !Set.of("SECRETARY", "DIRECTOR").containsAll(requested)) {
            throw new InvalidRequestException("Only administrative roles may be changed.");
        }
        roles.lockAdministrativeChanges();
        authorize(actorId, password);
        var target = account(targetId);
        var previous = Set.copyOf(roles.administrativeRoles(targetId));
        if (!requested.isEmpty() && !eligible(target)) {
            throw new BusinessConflictException("The account must be active, email verified and member validated.");
        }
        if (previous.contains("DIRECTOR") && !requested.contains("DIRECTOR")) {
            protectLastDirector(target);
        }
        if (!previous.equals(requested)) {
            roles.replace(targetId, requested, actorId, clock.instant());
            recordChange(actorId, targetId, "identity.roles.changed", java.util.Map.of(
                    "previousRoles", previous.stream().sorted().toList(),
                    "roles", requested.stream().sorted().toList()));
        }
    }

    @Transactional
    public void disable(UUID actorId, UUID targetId, String password) {
        roles.lockAdministrativeChanges();
        authorize(actorId, password);
        var target = account(targetId);
        if (roles.administrativeRoles(targetId).contains("DIRECTOR")) {
            protectLastDirector(target);
        }
        if (target.enabled()) {
            target.disable();
            recordChange(actorId, targetId, "identity.account.disabled", java.util.Map.of("enabled", false));
        }
    }

    private void recordChange(UUID actor, UUID target, String action, java.util.Map<String, Object> details) {
        var now = clock.instant();
        audit.record(new AuditTrail.AuditEvent(UUID.randomUUID(), actor, action, "user_account", target, details, now));
        for (var recipient : java.util.stream.Stream.of(actor, target).distinct().toList()) {
            outbox.publish(new OutboxPublisher.OutboxMessage(UUID.randomUUID(), "identity.administrative-access.changed",
                    "user_account", target, java.util.Map.of("recipientAccountId", recipient.toString(),
                    "targetAccountId", target.toString(), "action", action, "details", details), now));
        }
    }

    private void authorize(UUID actorId, String password) {
        var actor = account(actorId);
        if (!eligible(actor) || !roles.administrativeRoles(actorId).contains("DIRECTOR")
                || password == null || !passwords.matches(password, actor.passwordHash())) {
            throw new AccessDeniedException("Administrative action denied.");
        }
    }

    private void protectLastDirector(UserAccountEntity target) {
        if (eligible(target) && roles.directors().stream().filter(id -> !id.equals(target.id()))
                .map(this::account).noneMatch(this::eligible)) {
            throw new BusinessConflictException("The last active director cannot be removed or disabled.");
        }
    }

    private boolean eligible(UserAccountEntity account) {
        return account.canSignIn() && members.state(account.memberId()).verified();
    }

    private UserAccountEntity account(UUID id) {
        return accounts.findById(id).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }
}
