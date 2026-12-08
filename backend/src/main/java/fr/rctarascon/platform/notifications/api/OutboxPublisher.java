package fr.rctarascon.platform.notifications.api;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public interface OutboxPublisher {

    void publish(OutboxMessage message);

    record OutboxMessage(
            UUID eventId,
            String eventType,
            String aggregateType,
            UUID aggregateId,
            Map<String, Object> payload,
            Instant occurredAt) {

        public OutboxMessage {
            Objects.requireNonNull(eventId, "eventId is required");
            requireText(eventType, "eventType");
            requireText(aggregateType, "aggregateType");
            Objects.requireNonNull(aggregateId, "aggregateId is required");
            payload = Map.copyOf(Objects.requireNonNull(payload, "payload is required"));
            Objects.requireNonNull(occurredAt, "occurredAt is required");
        }

        private static void requireText(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(field + " must not be blank");
            }
        }
    }
}
