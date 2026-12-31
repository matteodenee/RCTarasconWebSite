package fr.rctarascon.platform.members;

import fr.rctarascon.platform.shared.security.StaffAuthorization;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.InvalidRequestException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MemberValidationService {
    private final JdbcTemplate jdbc;
    private final StaffAuthorization authorization;
    private final fr.rctarascon.platform.audit.api.AuditTrail audit;
    private final fr.rctarascon.platform.notifications.api.OutboxPublisher outbox;
    private final java.time.Clock clock;
    private static final String COLUMNS="id,first_name,last_name,birth_date,email,validation_status,created_at";
    private static final RowMapper<Request> MAPPER=(r,n) -> new Request(r.getObject("id",UUID.class),
        r.getString("first_name"),r.getString("last_name"),r.getObject("birth_date",LocalDate.class),
        r.getString("email"),r.getString("validation_status"),r.getTimestamp("created_at").toInstant());

    MemberValidationService(JdbcTemplate jdbc, StaffAuthorization authorization,
            fr.rctarascon.platform.audit.api.AuditTrail audit,
            fr.rctarascon.platform.notifications.api.OutboxPublisher outbox, java.time.Clock clock) {
        this.jdbc=jdbc; this.authorization=authorization;
        this.audit=audit; this.outbox=outbox; this.clock=clock;
    }

    @Transactional(readOnly=true)
    public Page listPending(UUID actor, int page, int size) {
        authorization.requireStaff(actor,false);
        if (page<0 || size<1 || size>50) throw new InvalidRequestException("Invalid pagination");
        var rows=jdbc.query("SELECT "+COLUMNS+" FROM member WHERE status='ACTIVE' AND origin='SELF_SIGNUP' AND validation_status='PENDING' ORDER BY created_at,id LIMIT ? OFFSET ?",
                MAPPER,size+1,(long)page*size);
        return new Page(rows.stream().limit(size).toList(),page,size,rows.size()>size);
    }

    @Transactional(readOnly=true)
    public Request inspect(UUID actor, UUID memberId) {
        authorization.requireStaff(actor,false);
        return find(memberId,false);
    }

    @Transactional
    public void decide(UUID actor, UUID memberId, String decision) {
        authorization.requireStaff(actor,true);
        if (!"VERIFIED".equals(decision) && !"REJECTED".equals(decision))
            throw new InvalidRequestException("Invalid decision");
        var current=find(memberId,true);
        if (decision.equals(current.validationStatus())) return;
        if (!"PENDING".equals(current.validationStatus())) throw new BusinessConflictException("Request already decided");
        jdbc.update("UPDATE member SET validation_status=?,updated_at=now() WHERE id=?",decision,memberId);
        var now=clock.instant();
        audit.record(new fr.rctarascon.platform.audit.api.AuditTrail.AuditEvent(UUID.randomUUID(),actor,
            "members.validation.decided","member",memberId,
            java.util.Map.of("previousStatus",current.validationStatus(),"decision",decision),now));
        outbox.publish(new fr.rctarascon.platform.notifications.api.OutboxPublisher.OutboxMessage(UUID.randomUUID(),
            "members.validation.decided","member",memberId,
            java.util.Map.of("memberId",memberId.toString(),"decision",decision),now));
    }

    private Request find(UUID id, boolean lock) {
        return jdbc.query("SELECT "+COLUMNS+" FROM member WHERE id=? AND status='ACTIVE' AND origin='SELF_SIGNUP'"+(lock?" FOR UPDATE":""),MAPPER,id)
            .stream().findFirst().orElseThrow(() -> new ResourceNotFoundException("Request not found"));
    }

    record Request(UUID memberId,String firstName,String lastName,LocalDate birthDate,String email,String validationStatus,Instant createdAt) {}
    record Page(List<Request> items,int page,int size,boolean hasNext) {}
}
