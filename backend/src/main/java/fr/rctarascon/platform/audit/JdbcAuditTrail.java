package fr.rctarascon.platform.audit;

import fr.rctarascon.platform.audit.api.AuditTrail;
import java.sql.Timestamp;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
class JdbcAuditTrail implements AuditTrail {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    JdbcAuditTrail(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void record(AuditEvent event) {
        jdbc.update("""
                INSERT INTO audit_log (id, actor_account_id, action, resource_type, resource_id, details, occurred_at)
                VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
                """, event.eventId(), event.actorAccountId(), event.action(), event.resourceType(),
                event.resourceId(), json.writeValueAsString(event.details()), Timestamp.from(event.occurredAt()));
    }
}
