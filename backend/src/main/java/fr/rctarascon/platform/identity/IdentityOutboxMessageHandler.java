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
    private static final String ADMINISTRATIVE_ACCESS_CHANGED = "identity.administrative-access.changed";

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
        return EMAIL_VERIFICATION_REQUESTED.equals(eventType) || ADMINISTRATIVE_ACCESS_CHANGED.equals(eventType)
            || "members.validation.decided".equals(eventType);
    }

    @Override
    public OutboundEmail prepare(String eventType, Map<String, Object> payload) {
        if (!supports(eventType)) {
            throw new IllegalArgumentException("Unsupported identity event: " + eventType);
        }
        if ("members.validation.decided".equals(eventType)) {
            var memberId=UUID.fromString(String.valueOf(payload.get("memberId")));
            var recipient=accounts.findByMemberId(memberId)
                .orElseThrow(() -> new IllegalStateException("Notification recipient is unavailable"));
            var result=switch(String.valueOf(payload.get("decision"))) {
                case "VERIFIED" -> "Votre fiche membre a été validée par le club. La vérification de votre email reste nécessaire pour accéder aux services.";
                case "REJECTED" -> "Votre demande de validation n’a pas été acceptée. Contactez le secrétariat du club pour faire le point.";
                default -> throw new IllegalArgumentException("Unsupported member decision");
            };
            return new OutboundEmail(recipient.email(),"Votre demande — RC Tarascon",result);
        }
        if (ADMINISTRATIVE_ACCESS_CHANGED.equals(eventType)) {
            var recipientId = UUID.fromString(String.valueOf(payload.get("recipientAccountId")));
            var recipient = accounts.findById(recipientId)
                    .orElseThrow(() -> new IllegalStateException("Notification recipient is unavailable"));
            var targetId = UUID.fromString(String.valueOf(payload.get("targetAccountId")));
            String change = switch (String.valueOf(payload.get("action"))) {
                case "identity.account.disabled" -> "a été désactivé";
                case "identity.roles.changed" -> "a fait l’objet d’une modification de ses rôles administratifs";
                default -> throw new IllegalArgumentException("Unsupported administrative notification action");
            };
            return new OutboundEmail(recipient.email(), "Modification des accès — RC Tarascon",
                    "Le compte " + targetId + " " + change + ".\n\n"
                    + "Si vous ne reconnaissez pas cette opération, contactez la direction du club.\n"
                    + "Les comptes sont personnels : ne transmettez jamais votre mot de passe.");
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
