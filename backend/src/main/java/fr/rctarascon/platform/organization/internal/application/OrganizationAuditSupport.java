package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.audit.api.AuditTrail;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class OrganizationAuditSupport {

    private final ObjectProvider<AuditTrail> auditTrail;

    public OrganizationAuditSupport(ObjectProvider<AuditTrail> auditTrail) {
        this.auditTrail = auditTrail;
    }

    public void record(String action, String resourceType, UUID resourceId, Map<String, Object> details) {
        UUID actorAccountId = resolveActorAccountId();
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

    private UUID resolveActorAccountId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            return null;
        }
        try {
            return UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
