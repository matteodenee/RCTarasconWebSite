package fr.rctarascon.platform.identity;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailVerificationService {

    private static final String PURPOSE = "EMAIL_VERIFICATION";

    private final AuthTokenRepository tokens;
    private final UserAccountRepository accounts;
    private final TokenHasher tokenHasher;
    private final Clock clock;

    EmailVerificationService(
            AuthTokenRepository tokens,
            UserAccountRepository accounts,
            TokenHasher tokenHasher,
            Clock clock) {
        this.tokens = tokens;
        this.accounts = accounts;
        this.tokenHasher = tokenHasher;
        this.clock = clock;
    }

    @Transactional
    void confirm(String rawToken) {
        var now = clock.instant();
        var token = tokens.findForUpdateByTokenHashAndPurpose(tokenHasher.hash(rawToken), PURPOSE)
                .filter(candidate -> !candidate.isConsumed())
                .filter(candidate -> candidate.accountId() != null)
                .filter(candidate -> candidate.expiresAt().isAfter(now))
                .orElseThrow(InvalidAuthTokenException::new);
        var account = accounts.findById(token.accountId()).orElseThrow(InvalidAuthTokenException::new);

        account.verifyEmail(now);
        token.consume(now);
    }
}
