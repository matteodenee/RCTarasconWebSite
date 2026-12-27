package fr.rctarascon.platform.members;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {"app.notifications.delivery-enabled=false", "app.auth.registration-requests-per-minute=100"})
@AutoConfigureMockMvc
@Testcontainers
class MemberValidationIntegrationTests {
    @Container static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:17-alpine");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired MemberValidationService service;
    @Autowired @org.springframework.beans.factory.annotation.Qualifier("identityOutboxMessageHandler")
    fr.rctarascon.platform.notifications.api.OutboxMessageHandler messages;
    UUID staff, target;

    @BeforeEach void fixture() {
        jdbc.update("DELETE FROM audit_log");
        jdbc.update("DELETE FROM outbox_event");
        jdbc.update("DELETE FROM auth_token");
        jdbc.update("DELETE FROM account_role");
        jdbc.update("DELETE FROM user_account");
        jdbc.update("DELETE FROM member");
        staff = create("staff@example.org", "VERIFIED");
        target = create("new@example.org", "PENDING");
        jdbc.update("INSERT INTO account_role(account_id,role_id,granted_at) SELECT id,(SELECT id FROM role WHERE code='SECRETARY'),now() FROM user_account WHERE member_id=?", staff);
    }

    UUID create(String email, String status) {
        var id = UUID.randomUUID();
        jdbc.update("INSERT INTO member VALUES (?, 'Alice','Martin','alice','martin','1987-04-12',?,'ACTIVE',?,'SELF_SIGNUP',now(),now())",id,email,status);
        jdbc.update("INSERT INTO user_account(id,member_id,email,password_hash,email_verified_at,enabled,created_at) VALUES (?,?,?,?,now(),true,now())",UUID.randomUUID(),id,email,encoder.encode("Strong-passphrase-2026"));
        return id;
    }

    MockHttpSession login(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/v1/auth/login").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\""+email+"\",\"password\":\"Strong-passphrase-2026\"}"))
                .andExpect(status().isNoContent()).andReturn().getRequest().getSession(false);
    }

    @Test void secretaryListsOnlyPendingMembersAndReadsMinimalDetails() throws Exception {
        var session = login("staff@example.org");
        mvc.perform(get("/api/v1/members/validation-requests").session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
            .andExpect(jsonPath("$.items[0].memberId").value(target.toString()))
            .andExpect(header().string("Cache-Control",org.hamcrest.Matchers.containsString("no-store")));
        mvc.perform(get("/api/v1/members/validation-requests/"+target).session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("new@example.org"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test void validationIsIdempotentButOppositeDecisionConflicts() throws Exception {
        var session = login("staff@example.org");
        for (int i=0;i<2;i++) mvc.perform(post("/api/v1/members/"+target+"/validation").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
            .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT validation_status FROM member WHERE id=?",String.class,target)).isEqualTo("VERIFIED");
        mvc.perform(post("/api/v1/members/"+target+"/validation").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"REJECTED\"}"))
            .andExpect(status().isConflict());
    }

    @Test void invalidPaginationAndDecisionsAreRejected() throws Exception {
        var session = login("staff@example.org");
        mvc.perform(get("/api/v1/members/validation-requests?size=51").session(session)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/members/"+target+"/validation").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"PENDING\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test void pendingAccountCannotReadOtherMembers() throws Exception {
        mvc.perform(get("/api/v1/members/validation-requests")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/members/validation-requests").session(login("new@example.org")))
            .andExpect(status().isForbidden());
    }

    @Test void decisionPublishesExactlyOneAuditAndNotification() throws Exception {
        var session=login("staff@example.org");
        for(int i=0;i<2;i++) mvc.perform(post("/api/v1/members/"+target+"/validation").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"REJECTED\"}"))
            .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log",Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event",Integer.class)).isEqualTo(1);
    }

    @Test void revokedStaffAndMissingCsrfCannotDecide() throws Exception {
        var session=login("staff@example.org");
        mvc.perform(post("/api/v1/members/"+target+"/validation").session(session)
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
            .andExpect(status().isForbidden());
        jdbc.update("DELETE FROM account_role");
        mvc.perform(post("/api/v1/members/"+target+"/validation").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
            .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT validation_status FROM member WHERE id=?",String.class,target)).isEqualTo("PENDING");
    }

    @Test void validationDoesNotVerifyEmailOrEnableTheAccount() throws Exception {
        var session=login("staff@example.org");
        jdbc.update("UPDATE user_account SET email_verified_at=NULL,enabled=false WHERE member_id=?",target);
        mvc.perform(post("/api/v1/members/"+target+"/validation").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
            .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT enabled FROM user_account WHERE member_id=?",Boolean.class,target)).isFalse();
        assertThat(jdbc.queryForObject("SELECT email_verified_at IS NULL FROM user_account WHERE member_id=?",Boolean.class,target)).isTrue();
    }

    @Test void outboxFailureRollsBackDecisionAndAudit() {
        var actor=jdbc.queryForObject("SELECT id FROM user_account WHERE member_id=?",UUID.class,staff);
        jdbc.execute("ALTER TABLE outbox_event ADD CONSTRAINT test_reject_decision CHECK (event_type <> 'members.validation.decided')");
        try {
            org.assertj.core.api.Assertions.assertThatThrownBy(()->service.decide(actor,target,"VERIFIED")).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("SELECT validation_status FROM member WHERE id=?",String.class,target)).isEqualTo("PENDING");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log",Integer.class)).isZero();
        } finally {jdbc.execute("ALTER TABLE outbox_event DROP CONSTRAINT test_reject_decision");}
    }

    @Test void simultaneousOppositeDecisionsProduceOnlyOneEvent() throws Exception {
        var actor=jdbc.queryForObject("SELECT id FROM user_account WHERE member_id=?",UUID.class,staff);
        var start=new java.util.concurrent.CountDownLatch(1);
        try(var executor=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var results=new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
            for(var decision:java.util.List.of("VERIFIED","REJECTED")) results.add(executor.submit(()->{
                start.await();
                try {service.decide(actor,target,decision);return true;}
                catch(fr.rctarascon.platform.shared.web.BusinessConflictException expected) {return false;}
            }));
            start.countDown();
            int successes=0;
            for(var result:results) if(result.get(15,java.util.concurrent.TimeUnit.SECONDS)) successes++;
            assertThat(successes).isEqualTo(1);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log",Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event",Integer.class)).isEqualTo(1);
    }

    @Test void directServiceChecksRevokedRoleAndRejectsOtherOrigins() {
        var actor=jdbc.queryForObject("SELECT id FROM user_account WHERE member_id=?",UUID.class,staff);
        jdbc.update("UPDATE member SET origin='STAFF' WHERE id=?",target);
        org.assertj.core.api.Assertions.assertThatThrownBy(()->service.decide(actor,target,"VERIFIED")).isInstanceOf(fr.rctarascon.platform.shared.web.ResourceNotFoundException.class);
        jdbc.update("DELETE FROM account_role");
        org.assertj.core.api.Assertions.assertThatThrownBy(()->service.decide(actor,target,"VERIFIED")).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test void notificationUsesLinkedAccountAndContainsNoOtherMemberData() {
        var mail=messages.prepare("members.validation.decided",java.util.Map.of("memberId",target.toString(),"decision","VERIFIED"));
        assertThat(mail.recipient()).isEqualTo("new@example.org");
        assertThat(mail.body()).contains("email").doesNotContain("staff@example.org","Strong-passphrase");
    }

    @Test void directorCanDecideAndOrdinaryVerifiedAccountCannotRead() throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED' WHERE id=?",target);
        mvc.perform(get("/api/v1/members/validation-requests").session(login("new@example.org")))
            .andExpect(status().isForbidden());
        jdbc.update("UPDATE member SET validation_status='PENDING' WHERE id=?",target);
        jdbc.update("UPDATE account_role SET role_id=(SELECT id FROM role WHERE code='DIRECTOR')");
        mvc.perform(post("/api/v1/members/"+target+"/validation").session(login("staff@example.org")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
            .andExpect(status().isNoContent());
    }

    @Test void paginationIsStableAndMissingOrInactiveMembersAreHidden() throws Exception {
        create("second@example.org","PENDING");
        var session=login("staff@example.org");
        mvc.perform(get("/api/v1/members/validation-requests?size=1").session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
            .andExpect(jsonPath("$.items[0].memberId").value(target.toString())).andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/api/v1/members/validation-requests?page=1&size=1").session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.hasNext").value(false));
        for(var query:java.util.List.of("page=-1","size=0")) mvc.perform(get("/api/v1/members/validation-requests?"+query).session(session)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/members/validation-requests/"+UUID.randomUUID()).session(session)).andExpect(status().isNotFound());
        jdbc.update("UPDATE member SET status='INACTIVE' WHERE id=?",target);
        mvc.perform(get("/api/v1/members/validation-requests/"+target).session(session)).andExpect(status().isNotFound());
    }

    @Test void disabledStaffSessionCannotDecide() throws Exception {
        var session=login("staff@example.org");
        jdbc.update("UPDATE user_account SET enabled=false WHERE member_id=?",staff);
        mvc.perform(post("/api/v1/members/"+target+"/validation").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"VERIFIED\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test void auditFailureRollsBackDecisionWithoutNotification() {
        var actor=jdbc.queryForObject("SELECT id FROM user_account WHERE member_id=?",UUID.class,staff);
        jdbc.execute("ALTER TABLE audit_log ADD CONSTRAINT test_reject_validation CHECK (action <> 'members.validation.decided')");
        try {
            org.assertj.core.api.Assertions.assertThatThrownBy(()->service.decide(actor,target,"VERIFIED")).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("SELECT validation_status FROM member WHERE id=?",String.class,target)).isEqualTo("PENDING");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event",Integer.class)).isZero();
        } finally {jdbc.execute("ALTER TABLE audit_log DROP CONSTRAINT test_reject_validation");}
    }
}
