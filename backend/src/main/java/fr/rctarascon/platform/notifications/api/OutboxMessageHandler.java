package fr.rctarascon.platform.notifications.api;

import java.util.Map;
import java.util.Objects;

public interface OutboxMessageHandler {

    boolean supports(String eventType);

    OutboundEmail prepare(String eventType, Map<String, Object> payload);

    record OutboundEmail(String recipient, String subject, String body) {
        public OutboundEmail {
            requireText(recipient, "recipient");
            requireText(subject, "subject");
            requireText(body, "body");
        }

        private static void requireText(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(field + " must not be blank");
            }
        }
    }
}
