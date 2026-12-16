package fr.rctarascon.platform.identity;

import fr.rctarascon.platform.members.api.MemberAccess;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountSessions {
    private final UserAccountRepository accounts;
    private final MemberAccess members;
    private final AccountRolesRepository roles;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final String dummyHash;

    AccountSessions(UserAccountRepository accounts, MemberAccess members, PasswordEncoder passwords, Clock clock,
            AccountRolesRepository roles) {
        this.accounts = accounts;
        this.members = members;
        this.roles = roles;
        this.passwords = passwords;
        this.clock = clock;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    UUID signIn(String email, String password) {
        var account = accounts.findByEmailIgnoreCase(email.strip());
        boolean matches = passwords.matches(password, account.map(UserAccountEntity::passwordHash).orElse(dummyHash));
        if (!matches || account.isEmpty() || !account.get().canSignIn()) {
            throw new BadCredentialsException("Authentication failed");
        }
        account.get().loggedIn(clock.instant());
        return account.get().id();
    }

    @Transactional(readOnly = true)
    Summary summary(UUID accountId) {
        var account = accounts.findById(accountId).filter(UserAccountEntity::canSignIn)
                .orElseThrow(() -> new BadCredentialsException("Authentication failed"));
        var state = members.state(account.memberId());
        return new Summary(account.id(), account.memberId(), account.email(), state.validationStatus(),
                state.verified()
                    ? java.util.stream.Stream.concat(java.util.stream.Stream.of("USER"),
                            roles.administrativeRoles(accountId).stream()).toList()
                    : List.of());
    }

    UsernamePasswordAuthenticationToken authentication(Summary summary) {
        return UsernamePasswordAuthenticationToken.authenticated(new AccountPrincipal(summary.accountId()), null,
                summary.roles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList());
    }

    record Summary(UUID accountId, UUID memberId, String email, String validationStatus, List<String> roles) {}
}
