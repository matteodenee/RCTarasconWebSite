package fr.rctarascon.platform.identity;

import java.time.Clock;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountActivationService {

    private static final String PURPOSE = "ACCOUNT_ACTIVATION";

    private final AuthTokenRepository tokens;
    private final UserAccountRepository accounts;
    private final TokenHasher tokenHasher;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    AccountActivationService(
            AuthTokenRepository tokens,
            UserAccountRepository accounts,
            TokenHasher tokenHasher,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.tokens = tokens;
        this.accounts = accounts;
        this.tokenHasher = tokenHasher;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    void activate(String rawToken, String password) {
        var now = clock.instant();
        var token = tokens.findForUpdateByTokenHashAndPurpose(tokenHasher.hash(rawToken), PURPOSE)
                .filter(candidate -> !candidate.isConsumed())
                .filter(candidate -> candidate.accountId() != null)
                .filter(candidate -> candidate.expiresAt().isAfter(now))
                .orElseThrow(InvalidAuthTokenException::new);
        var account = accounts.findById(token.accountId()).orElseThrow(InvalidAuthTokenException::new);

        account.activateFromInvitation(passwordEncoder.encode(password), now);
        token.consume(now);
    }
}
