package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.audit.api.AuditTrail;
import fr.rctarascon.platform.shared.security.CurrentAccountProvider;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class OrganizationAuditSupport {

    private final ObjectProvider<AuditTrail> auditTrail;
    private final CurrentAccountProvider currentAccountProvider;

    public OrganizationAuditSupport(
            ObjectProvider<AuditTrail> auditTrail,
            CurrentAccountProvider currentAccountProvider) {
        this.auditTrail = auditTrail;
        this.currentAccountProvider = currentAccountProvider;
    }

    public void record(String action, String resourceType, UUID resourceId, Map<String, Object> details) {
        UUID actorAccountId = currentAccountProvider.currentAccountId().orElse(null);
        Instant now = Instant.now();
        auditTrail.ifAvailable(trail -> trail.record(new AuditTrail.AuditEvent(
                UUID.randomUUID(),
                actorAccountId,
                action,
                resourceType,
                resourceId,
                details,
                now)));
    }
}
