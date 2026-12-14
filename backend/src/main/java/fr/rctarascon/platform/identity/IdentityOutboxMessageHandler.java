package fr.rctarascon.platform.identity;

import fr.rctarascon.platform.notifications.api.OutboxMessageHandler;
import java.util.Map;
import java.util.UUID;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class IdentityOutboxMessageHandler implements OutboxMessageHandler {

    private static final String EMAIL_VERIFICATION_REQUESTED = "identity.email-verification.requested";

    private final AuthTokenRepository tokens;
    private final UserAccountRepository accounts;
    private final TokenHasher tokenHasher;
    private final String frontendBaseUrl;
    private final Clock clock;

    IdentityOutboxMessageHandler(
            AuthTokenRepository tokens,
            UserAccountRepository accounts,
            TokenHasher tokenHasher,
            Clock clock,
            @Value("${app.frontend-base-url}") String frontendBaseUrl) {
        this.tokens = tokens;
        this.accounts = accounts;
        this.tokenHasher = tokenHasher;
        this.clock = clock;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @Override
    public boolean supports(String eventType) {
        return EMAIL_VERIFICATION_REQUESTED.equals(eventType);
    }

    @Override
    public OutboundEmail prepare(String eventType, Map<String, Object> payload) {
        if (!supports(eventType)) {
            throw new IllegalArgumentException("Unsupported identity event: " + eventType);
        }
        var tokenId = UUID.fromString(String.valueOf(payload.get("tokenId")));
        var token = tokens.findById(tokenId)
                .filter(candidate -> !candidate.isConsumed())
                .filter(candidate -> candidate.accountId() != null && candidate.expiresAt().isAfter(clock.instant()))
                .orElseThrow(() -> new IllegalStateException("Verification token is unavailable"));
        var account = accounts.findById(token.accountId())
                .orElseThrow(() -> new IllegalStateException("Verification account is unavailable"));
        var rawToken = tokenHasher.rawToken(token.id(), token.accountId(), token.purpose());
        return new OutboundEmail(
                account.email(),
                "Vérifiez votre adresse email — RC Tarascon",
                "Confirmez votre adresse email en ouvrant ce lien :\n\n"
                        + frontendBaseUrl + "/verification-email#token=" + rawToken
                        + "\n\nCe lien est valable 24 heures et ne peut être utilisé qu’une fois.");
    }
}
