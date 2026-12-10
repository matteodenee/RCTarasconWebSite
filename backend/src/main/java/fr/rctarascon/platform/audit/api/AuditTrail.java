package fr.rctarascon.platform.audit.api;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public interface AuditTrail {

    void record(AuditEvent event);

    record AuditEvent(
            UUID eventId,
            UUID actorAccountId,
            String action,
            String resourceType,
            UUID resourceId,
            Map<String, Object> details,
            Instant occurredAt) {

        public AuditEvent {
            Objects.requireNonNull(eventId, "eventId is required");
            requireText(action, "action");
            requireText(resourceType, "resourceType");
            Objects.requireNonNull(resourceId, "resourceId is required");
            details = Map.copyOf(Objects.requireNonNull(details, "details is required"));
            Objects.requireNonNull(occurredAt, "occurredAt is required");
        }

        private static void requireText(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(field + " must not be blank");
            }
        }
    }
}
