package fr.rctarascon.platform.identity;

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
class SessionAuthenticationTests {
    @Container static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:17-alpine");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired tools.jackson.databind.ObjectMapper json;
    @Autowired AdministrativeRolesService administrativeRoles;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @Autowired IdentityOutboxMessageHandler identityMessages;

    @Test void foreignAuthenticatedPrincipalCannotReturnAnEmptyAccount() throws Exception {
        mvc.perform(get("/api/v1/auth/me")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("foreign")))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @org.springframework.test.annotation.DirtiesContext(methodMode = org.springframework.test.annotation.DirtiesContext.MethodMode.BEFORE_METHOD)
    void browserCookieCsrfFlowCreatesAndClosesSession() throws Exception {
        var csrfResponse = mvc.perform(get("/api/v1/auth/csrf")).andReturn().getResponse();
        var token = json.readTree(csrfResponse.getContentAsString());
        var result = mvc.perform(post("/api/v1/auth/login")
            .cookie(csrfResponse.getCookie("XSRF-TOKEN"))
            .header(token.get("headerName").asText(), token.get("token").asText())
            .contentType(MediaType.APPLICATION_JSON).content(credentials()))
            .andExpect(status().isNoContent()).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
        var next = mvc.perform(get("/api/v1/auth/csrf").session(session)).andReturn().getResponse();
        var nextToken = json.readTree(next.getContentAsString());
        mvc.perform(post("/api/v1/auth/logout").session(session).cookie(next.getCookie("XSRF-TOKEN"))
            .header(nextToken.get("headerName").asText(), nextToken.get("token").asText()))
            .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }

    @BeforeEach void fixture() {
        jdbc.update("DELETE FROM audit_log");
        jdbc.update("DELETE FROM outbox_event");
        jdbc.update("DELETE FROM auth_token");
        jdbc.update("DELETE FROM account_role");
        jdbc.update("DELETE FROM user_account");
        jdbc.update("DELETE FROM member");
        var member = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO member VALUES (?, 'Alice', 'Martin', 'alice', 'martin', '1987-04-12',
            'alice@example.org', 'ACTIVE', 'PENDING', 'SELF_SIGNUP', now(), now())
            """, member);
        jdbc.update("""
            INSERT INTO user_account (id, member_id, email, password_hash, email_verified_at, enabled, created_at)
            VALUES (?, ?, 'alice@example.org', ?, now(), true, now())
            """, UUID.randomUUID(), member, encoder.encode("Strong-passphrase-2026"));
    }

    @Test void pendingAccountCanSeeOnlyItsMinimalAccountAndLogout() throws Exception {
        var before = new MockHttpSession();
        var oldId = before.getId();
        var session = login(before);
        assertThat(session.getId()).isNotEqualTo(oldId);
        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("alice@example.org"))
            .andExpect(jsonPath("$.memberId").isNotEmpty())
            .andExpect(jsonPath("$.validationStatus").value("PENDING"))
            .andExpect(jsonPath("$.roles").isEmpty())
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(get("/api/v1/seasons").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test void permissionsRefreshAfterValidationAndAccountDisable() throws Exception {
        var session = login(new MockHttpSession());
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        mvc.perform(get("/api/v1/seasons").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(jsonPath("$.roles[0]").value("USER"));
        mvc.perform(post("/api/v1/teams").session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Test\"}"))
            .andExpect(status().isForbidden());
        jdbc.update("UPDATE user_account SET enabled=false");
        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isUnauthorized());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test void invalidCredentialsAndUnverifiedEmailNeverOpenASession() throws Exception {
        mvc.perform(post("/api/v1/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"alice@example.org\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
        jdbc.update("UPDATE user_account SET email_verified_at=NULL");
        mvc.perform(post("/api/v1/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(credentials())).andExpect(status().isUnauthorized());
    }

    @Test void loginAndLogoutRequireCsrf() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials()))
            .andExpect(status().isForbidden());
        var session = login(new MockHttpSession());
        mvc.perform(post("/api/v1/auth/logout").session(session)).andExpect(status().isForbidden());
    }

    @Test void persistedAdministrativeRolesRefreshOnTheNextRequest() throws Exception {
        requireRoleSchema();
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        var session = login(new MockHttpSession());
        grantRole("SECRETARY");
        mvc.perform(get("/api/v1/auth/me").session(session))
            .andExpect(jsonPath("$.roles", org.hamcrest.Matchers.containsInAnyOrder("USER", "SECRETARY")));
        jdbc.update("DELETE FROM account_role");
        mvc.perform(get("/api/v1/auth/me").session(session))
            .andExpect(jsonPath("$.roles", org.hamcrest.Matchers.contains("USER")));
    }

    @Test void administrativeRolesNeverBypassMemberValidation() throws Exception {
        requireRoleSchema();
        grantRole("DIRECTOR");
        var session = login(new MockHttpSession());
        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(jsonPath("$.roles").isEmpty());
        mvc.perform(get("/api/v1/seasons").session(session)).andExpect(status().isForbidden());
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        mvc.perform(get("/api/v1/auth/me").session(session))
            .andExpect(jsonPath("$.roles", org.hamcrest.Matchers.containsInAnyOrder("USER", "DIRECTOR")));
        jdbc.update("UPDATE member SET validation_status='PENDING'");
        mvc.perform(get("/api/v1/auth/me").session(session)).andExpect(jsonPath("$.roles").isEmpty());
    }

    private void requireRoleSchema() {
        assertThat(jdbc.queryForObject("SELECT to_regclass('account_role') IS NOT NULL", Boolean.class))
            .as("persistent administrative role assignments are migrated").isTrue();
    }

    @Test void directorCanGrantAndRemoveRolesWithOwnPassword() throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("DIRECTOR");
        var session = login(new MockHttpSession());
        var target = secondAccount();
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("SECRETARY")))
            .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role WHERE account_id=?", Integer.class, target)).isEqualTo(1);
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("DIRECTOR")))
            .andExpect(status().isNoContent());
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[],\"password\":\"Strong-passphrase-2026\"}"))
            .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role WHERE account_id=?", Integer.class, target)).isZero();
    }

    @Test void lastDirectorCannotBeRemovedOrDisabled() throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("DIRECTOR");
        var session = login(new MockHttpSession());
        var actor = jdbc.queryForObject("SELECT id FROM user_account", UUID.class);
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", actor).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("SECRETARY")))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/admin/accounts/{id}/disable", actor).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"Strong-passphrase-2026\"}"))
            .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT enabled FROM user_account WHERE id=?", Boolean.class, actor)).isTrue();
    }

    @Test void roleMutationRequiresDirectorCsrfAndPasswordAndEligibleTarget() throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        var session = login(new MockHttpSession());
        var target = secondAccount();
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("DIRECTOR"))).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("DIRECTOR"))).andExpect(status().isForbidden());
        jdbc.update("INSERT INTO account_role SELECT id, (SELECT id FROM role WHERE code='DIRECTOR'), now(), NULL FROM user_account WHERE email='alice@example.org'");
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session)
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("DIRECTOR"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"DIRECTOR\"],\"password\":\"wrong\"}"))
            .andExpect(status().isForbidden());
        jdbc.update("UPDATE user_account SET email_verified_at=NULL WHERE id=?", target);
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("DIRECTOR"))).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role WHERE account_id=?", Integer.class, target)).isZero();
    }

    private UUID secondAccount() {
        var member = UUID.randomUUID();
        var account = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO member VALUES (?, 'Bob', 'Test', 'bob', 'test', NULL,
            'bob@example.org', 'ACTIVE', 'VERIFIED', 'STAFF', now(), now())
            """, member);
        jdbc.update("""
            INSERT INTO user_account (id, member_id, email, password_hash, email_verified_at, enabled, created_at)
            VALUES (?, ?, 'bob@example.org', ?, now(), true, now())
            """, account, member, encoder.encode("Strong-passphrase-2026"));
        return account;
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
    void simultaneousDirectorChangesLeaveOneActiveDirector(boolean disableFirst) throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        var first = jdbc.queryForObject("SELECT id FROM user_account", UUID.class);
        var second = secondAccount();
        assertThat(jdbc.update("""
            INSERT INTO account_role (account_id, role_id, granted_at)
            SELECT a.id, r.id, now() FROM user_account a CROSS JOIN role r WHERE r.code='DIRECTOR'
            """)).isEqualTo(2);
        var ready = new java.util.concurrent.CountDownLatch(2);
        var start = new java.util.concurrent.CountDownLatch(1);
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var results = new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
            for (var id : java.util.List.of(first, second)) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, java.util.concurrent.TimeUnit.SECONDS)) throw new AssertionError("Start timeout");
                    try {
                        if (disableFirst && id.equals(first)) {
                            administrativeRoles.disable(id, id, "Strong-passphrase-2026");
                        } else {
                            administrativeRoles.replace(id, id, java.util.Set.of(), "Strong-passphrase-2026");
                        }
                        return true;
                    } catch (fr.rctarascon.platform.shared.web.BusinessConflictException expected) {
                        return false;
                    }
                }));
            }
            assertThat(ready.await(10, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            start.countDown();
            int successful = 0;
            for (var result : results) if (result.get(15, java.util.concurrent.TimeUnit.SECONDS)) successful++;
            assertThat(successful).isEqualTo(1);
        }
        assertThat(jdbc.queryForObject("""
            SELECT count(*) FROM account_role ar JOIN role r ON r.id=ar.role_id
            JOIN user_account a ON a.id=ar.account_id
            WHERE r.code='DIRECTOR' AND a.enabled AND a.email_verified_at IS NOT NULL
            """, Integer.class)).isEqualTo(1);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"PENDING", "REJECTED"})
    void unvalidatedMemberCannotReceiveAdministrativeRoles(String validation) throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("DIRECTOR");
        var session = login(new MockHttpSession());
        var target = secondAccount();
        jdbc.update("UPDATE member SET validation_status=? WHERE id=(SELECT member_id FROM user_account WHERE id=?)", validation, target);
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("DIRECTOR")))
            .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role WHERE account_id=?", Integer.class, target)).isZero();
    }

    @Test void serviceRechecksRevokedDirectorRatherThanTrustingSessionRole() {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        var actor = jdbc.queryForObject("SELECT id FROM user_account", UUID.class);
        grantRole("DIRECTOR");
        jdbc.update("DELETE FROM account_role WHERE account_id=?", actor);
        var target = secondAccount();
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
            administrativeRoles.replace(actor, target, java.util.Set.of("DIRECTOR"), "Strong-passphrase-2026"))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role", Integer.class)).isZero();
    }

    private String roleRequest(String role) {
        return "{\"roles\":[\"" + role + "\"],\"password\":\"Strong-passphrase-2026\"}";
    }

    @Test void roleChangeIsAuditedAndNotifiedOnceAndRollsBackAtomically() {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("DIRECTOR");
        var actor = jdbc.queryForObject("SELECT id FROM user_account", UUID.class);
        var target = secondAccount();
        var tx = new org.springframework.transaction.support.TransactionTemplate(transactions);
        tx.executeWithoutResult(status -> {
            administrativeRoles.replace(actor, target, java.util.Set.of("SECRETARY"), "Strong-passphrase-2026");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE resource_id=?", Integer.class, target)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event WHERE aggregate_id=?", Integer.class, target)).isEqualTo(2);
            status.setRollbackOnly();
        });
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role WHERE account_id=?", Integer.class, target)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Integer.class)).isZero();
        administrativeRoles.replace(actor, target, java.util.Set.of("SECRETARY"), "Strong-passphrase-2026");
        administrativeRoles.replace(actor, target, java.util.Set.of("SECRETARY"), "Strong-passphrase-2026");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE actor_account_id=? AND resource_id=?", Integer.class, actor, target)).isEqualTo(1);
        assertThat(jdbc.queryForList("SELECT payload->>'recipientAccountId' FROM outbox_event", String.class))
            .containsExactlyInAnyOrder(actor.toString(), target.toString());
        assertThat(jdbc.queryForObject("SELECT details::text FROM audit_log", String.class))
            .contains("SECRETARY").doesNotContain("Strong-passphrase", "password");
    }

    @Test void disablingAccountIsAuditedAndNotifiedOnlyOnce() {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("DIRECTOR");
        var actor = jdbc.queryForObject("SELECT id FROM user_account", UUID.class);
        var target = secondAccount();
        administrativeRoles.disable(actor, target, "Strong-passphrase-2026");
        administrativeRoles.disable(actor, target, "Strong-passphrase-2026");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE resource_id=?", Integer.class, target)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event WHERE aggregate_id=?", Integer.class, target)).isEqualTo(2);
    }

    @Test void administrativeNotificationCanInformADisabledRecipient() {
        var target = secondAccount();
        jdbc.update("UPDATE user_account SET enabled=false WHERE id=?", target);
        var eventType = "identity.administrative-access.changed";
        assertThat(identityMessages.supports(eventType)).isTrue();
        var mail = identityMessages.prepare(eventType, java.util.Map.of(
            "recipientAccountId", target.toString(), "targetAccountId", target.toString(),
            "action", "identity.account.disabled", "details", java.util.Map.of("enabled", false)));
        assertThat(mail.recipient()).isEqualTo("bob@example.org");
        assertThat(mail.body()).contains("désactivé").doesNotContain("Strong-passphrase", "password_hash");
    }

    @Test void directorCanInspectOnlyMinimalAccountAccessDetails() throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("DIRECTOR");
        var target = secondAccount();
        var session = login(new MockHttpSession());
        var response = mvc.perform(get("/api/v1/admin/accounts/" + target).session(session))
            .andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
            .andExpect(jsonPath("$.accountId").value(target.toString()))
            .andExpect(jsonPath("$.email").value("bob@example.org"))
            .andExpect(jsonPath("$.enabled").value(true))
            .andExpect(jsonPath("$.eligible").value(true))
            .andExpect(jsonPath("$.roles").isEmpty()).andReturn().getResponse();
        assertThat(json.readTree(response.getContentAsString()).size()).isEqualTo(5);
        mvc.perform(get("/api/v1/admin/accounts/" + UUID.randomUUID()).session(session))
            .andExpect(status().isNotFound());
        jdbc.update("UPDATE user_account SET enabled=false WHERE id=?", target);
        mvc.perform(get("/api/v1/admin/accounts/" + target).session(session))
            .andExpect(jsonPath("$.eligible").value(false));
        jdbc.update("DELETE FROM account_role");
        mvc.perform(get("/api/v1/admin/accounts/" + target).session(session))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/accounts/" + target)).andExpect(status().isUnauthorized());
    }

    @Test void technicalBootstrapIsExplicitEligibleAuditedAndIdempotent() throws Exception {
        var target = secondAccount();
        technicalGrant(target, "bootstrap", "TICKET-2026-001");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role WHERE account_id=?", Integer.class, target)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE actor_account_id IS NULL AND details->>'approvalReference'='TICKET-2026-001'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Integer.class)).isEqualTo(1);
        technicalGrant(target, "recovery", "TICKET-2026-002");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Integer.class)).isEqualTo(1);
    }

    @Test void technicalGrantRejectsInvalidTargetAndBootstrapWithExistingDirector() throws Exception {
        var actor = jdbc.queryForObject("SELECT id FROM user_account", UUID.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> technicalGrant(actor, "bootstrap", "TICKET-2026-003"))
            .isInstanceOf(org.springframework.dao.DataAccessException.class);
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("DIRECTOR");
        var target = secondAccount();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> technicalGrant(target, "bootstrap", "TICKET-2026-004"))
            .isInstanceOf(org.springframework.dao.DataAccessException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> technicalGrant(target, "recovery", ""))
            .isInstanceOf(org.springframework.dao.DataAccessException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Integer.class)).isZero();
        technicalGrant(target, "recovery", "TICKET-2026-005");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Integer.class)).isEqualTo(2);
    }

    private void technicalGrant(UUID target, String mode, String reference) throws Exception {
        var script = java.nio.file.Files.readString(java.nio.file.Path.of("ops/director-grant.sql"));
        new org.springframework.transaction.support.TransactionTemplate(transactions).executeWithoutResult(status -> {
            jdbc.queryForObject("SELECT set_config('rct.target_account', ?, true)", String.class, target.toString());
            jdbc.queryForObject("SELECT set_config('rct.operation_mode', ?, true)", String.class, mode);
            jdbc.queryForObject("SELECT set_config('rct.approval_reference', ?, true)", String.class, reference);
            jdbc.queryForObject("SELECT set_config('rct.confirmation', 'GRANT DIRECTOR', true)", String.class);
            jdbc.execute(script);
        });
    }

    @Test void technicalGrantRollsBackAssignmentAuditAndNotificationsTogether() throws Exception {
        var target = secondAccount();
        new org.springframework.transaction.support.TransactionTemplate(transactions).executeWithoutResult(status -> {
            try { technicalGrant(target, "bootstrap", "TICKET-2026-006"); }
            catch (Exception failure) { throw new IllegalStateException(failure); }
            assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Integer.class)).isEqualTo(1);
            status.setRollbackOnly();
        });
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_role", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Integer.class)).isZero();
    }

    @Test void secretaryCannotReadOrMutateAdministrativeAccess() throws Exception {
        jdbc.update("UPDATE member SET validation_status='VERIFIED'");
        grantRole("SECRETARY");
        var target = secondAccount();
        var session = login(new MockHttpSession());
        mvc.perform(get("/api/v1/admin/accounts/" + target).session(session)).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/admin/accounts/{id}/roles", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(roleRequest("DIRECTOR"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/admin/accounts/{id}/disable", target).session(session).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"Strong-passphrase-2026\"}"))
            .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Integer.class)).isZero();
    }

    private void grantRole(String code) {
        assertThat(jdbc.update("""
            INSERT INTO account_role (account_id, role_id, granted_at)
            SELECT a.id, r.id, now() FROM user_account a CROSS JOIN role r WHERE r.code = ?
            """, code)).isEqualTo(1);
    }

    private MockHttpSession login(MockHttpSession session) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/v1/auth/login").session(session).with(csrf())
            .with(request -> {
                request.setRequestedSessionId(session.getId());
                request.setRequestedSessionIdValid(true);
                return request;
            })
            .contentType(MediaType.APPLICATION_JSON).content(credentials()))
            .andExpect(status().isNoContent()).andReturn().getRequest().getSession(false);
    }
    private String credentials() {
        return "{\"email\":\"ALICE@example.org\",\"password\":\"Strong-passphrase-2026\"}";
    }
}
