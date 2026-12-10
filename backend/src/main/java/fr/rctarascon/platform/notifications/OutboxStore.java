package fr.rctarascon.platform.notifications;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class OutboxStore {

    private final JdbcTemplate jdbc;

    OutboxStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    Optional<ClaimedOutboxMessage> claimNext() {
        var now = Instant.now();
        jdbc.update(
                """
                UPDATE outbox_event
                SET status = 'FAILED', last_error = 'Delivery lease expired'
                WHERE status = 'PROCESSING' AND next_attempt_at <= ?
                """,
                Timestamp.from(now));
        var claimed = jdbc.query(
                """
                WITH candidate AS (
                    SELECT id
                    FROM outbox_event
                    WHERE status IN ('PENDING', 'FAILED') AND next_attempt_at <= ? AND attempt_count < 8
                    ORDER BY occurred_at
                    FOR UPDATE SKIP LOCKED
                    LIMIT 1
                )
                UPDATE outbox_event event
                SET status = 'PROCESSING', attempt_count = attempt_count + 1, next_attempt_at = ?
                FROM candidate
                WHERE event.id = candidate.id
                RETURNING event.id, event.event_type, event.payload::text, event.attempt_count
                """,
                (resultSet, rowNumber) -> new ClaimedOutboxMessage(
                        resultSet.getObject("id", UUID.class),
                        resultSet.getString("event_type"),
                        resultSet.getString("payload"),
                        resultSet.getInt("attempt_count")),
                Timestamp.from(now),
                Timestamp.from(now.plus(5, ChronoUnit.MINUTES)));
        return claimed.stream().findFirst();
    }

    void markProcessed(UUID id) {
        jdbc.update(
                """
                UPDATE outbox_event
                SET status = 'PROCESSED', processed_at = ?, last_error = NULL
                WHERE id = ? AND status = 'PROCESSING'
                """,
                Timestamp.from(Instant.now()),
                id);
    }

    void markFailed(UUID id, int attemptCount, String error) {
        var delayMinutes = Math.min(60, 1L << Math.min(attemptCount, 6));
        jdbc.update(
                """
                UPDATE outbox_event
                SET status = 'FAILED', next_attempt_at = ?, last_error = ?
                WHERE id = ? AND status = 'PROCESSING'
                """,
                Timestamp.from(Instant.now().plus(delayMinutes, ChronoUnit.MINUTES)),
                truncate(error),
                id);
    }

    private String truncate(String error) {
        var safeError = error == null || error.isBlank() ? "Unknown delivery error" : error;
        return safeError.substring(0, Math.min(1000, safeError.length()));
    }

    record ClaimedOutboxMessage(UUID id, String eventType, String payload, int attemptCount) {}
}
