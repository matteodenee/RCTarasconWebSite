package fr.rctarascon.platform.identity;

import fr.rctarascon.platform.members.api.MemberRegistration;
import fr.rctarascon.platform.members.api.MemberRegistration.CreatedMember;
import fr.rctarascon.platform.members.api.MemberRegistration.PendingMemberRequest;
import fr.rctarascon.platform.members.api.MemberRegistration.PotentialMemberMatch;
import fr.rctarascon.platform.notifications.api.OutboxPublisher;
import fr.rctarascon.platform.notifications.api.OutboxPublisher.OutboxMessage;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicRegistrationService {

    private static final Duration VERIFICATION_VALIDITY = Duration.ofHours(24);

    private final MemberRegistration memberRegistration;
    private final UserAccountRepository accounts;
    private final AuthTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenHasher tokenHasher;
    private final OutboxPublisher outboxPublisher;
    private final EntityManager entityManager;
    private final Clock clock;

    PublicRegistrationService(
            MemberRegistration memberRegistration,
            UserAccountRepository accounts,
            AuthTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            TokenHasher tokenHasher,
            OutboxPublisher outboxPublisher,
            EntityManager entityManager,
            Clock clock) {
        this.memberRegistration = memberRegistration;
        this.accounts = accounts;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenHasher = tokenHasher;
        this.outboxPublisher = outboxPublisher;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public RegistrationReceipt register(RegisterAccountCommand command) {
        var email = normalizeEmail(command.email());
        lockEmail(email);

        if (accounts.existsByEmailIgnoreCase(email)) {
            return RegistrationReceipt.accepted();
        }

        var memberResult = memberRegistration.createPendingMember(new PendingMemberRequest(
                command.firstName(),
                command.lastName(),
                command.birthDate(),
                email));
        if (memberResult instanceof PotentialMemberMatch) {
            return RegistrationReceipt.accepted();
        }
        var memberId = ((CreatedMember) memberResult).memberId();

        var now = clock.instant();
        var account = accounts.save(new UserAccountEntity(
                UUID.randomUUID(),
                memberId,
                email,
                passwordEncoder.encode(command.password()),
                now));
        var tokenId = UUID.randomUUID();
        var rawToken = tokenHasher.rawToken(tokenId, account.id(), "EMAIL_VERIFICATION");
        tokens.save(new AuthTokenEntity(
                tokenId,
                account.id(),
                "EMAIL_VERIFICATION",
                tokenHasher.hash(rawToken),
                now.plus(VERIFICATION_VALIDITY),
                now));
        outboxPublisher.publish(new OutboxMessage(
                UUID.randomUUID(),
                "identity.email-verification.requested",
                "user_account",
                account.id(),
                Map.of("tokenId", tokenId.toString()),
                now));
        return RegistrationReceipt.accepted();
    }

    private void lockEmail(String email) {
        entityManager.createNativeQuery("SELECT pg_advisory_xact_lock(hashtextextended(?1, 0))")
                .setParameter(1, "registration-email|" + email)
                .getSingleResult();
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public record RegisterAccountCommand(
            String firstName,
            String lastName,
            LocalDate birthDate,
            String email,
            String password) {

        public RegisterAccountCommand {
            requireText(firstName, "firstName");
            requireText(lastName, "lastName");
            Objects.requireNonNull(birthDate, "birthDate is required");
            requireText(email, "email");
            requireText(password, "password");
        }

        private static void requireText(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(field + " must not be blank");
            }
        }
    }

    public record RegistrationReceipt(String status) {
        static RegistrationReceipt accepted() {
            return new RegistrationReceipt("ACCEPTED");
        }
    }
}
