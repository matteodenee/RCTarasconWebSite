package fr.rctarascon.platform.notifications;

import fr.rctarascon.platform.notifications.api.OutboxPublisher;
import java.sql.Timestamp;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
class JdbcOutboxPublisher implements OutboxPublisher {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    JdbcOutboxPublisher(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(OutboxMessage message) {
        jdbc.update(
                """
                INSERT INTO outbox_event (
                    id, event_type, aggregate_type, aggregate_id, payload,
                    occurred_at, status, next_attempt_at
                ) VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?, 'PENDING', ?)
                """,
                message.eventId(),
                message.eventType(),
                message.aggregateType(),
                message.aggregateId(),
                serialize(message),
                Timestamp.from(message.occurredAt()),
                Timestamp.from(message.occurredAt()));
    }

    private String serialize(OutboxMessage message) {
        try {
            return objectMapper.writeValueAsString(message.payload());
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("Outbox payload is not serializable", exception);
        }
    }
}
