package fr.rctarascon.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PublicRegistrationApiIntegrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("rct_platform")
            .withUsername("rct_test")
            .withPassword("rct_test");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.notifications.delivery-enabled", () -> "false");
        registry.add("app.auth.registration-requests-per-minute", () -> "100");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TokenHasher tokenHasher;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private tools.jackson.databind.ObjectMapper objectMapper;

    @Test
    @org.springframework.test.annotation.DirtiesContext(methodMode = org.springframework.test.annotation.DirtiesContext.MethodMode.BEFORE_METHOD)
    void browserCsrfCookieAndResponseTokenPermitRegistration() throws Exception {
        var response = mockMvc.perform(get("/api/v1/auth/csrf")).andReturn().getResponse();
        var payload = objectMapper.readTree(response.getContentAsString());
        var cookie = response.getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        mockMvc.perform(post("/api/v1/auth/register")
                        .cookie(cookie)
                        .header(payload.get("headerName").asText(), payload.get("token").asText())
                        .contentType(MediaType.APPLICATION_JSON).content(validRegistrationJson()))
                .andExpect(status().isAccepted());
    }

    @Test
    void uppercaseExistingAccountEmailStillReturnsAcceptedWithoutCreatingAMember() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(validRegistrationJson()))
                .andExpect(status().isAccepted());
        jdbc.update("UPDATE user_account SET email = 'PARENT@EXAMPLE.ORG'");
        jdbc.update("UPDATE member SET email = 'contact@example.org'");
        mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationJson().replace("Alice", "Other").replace("Martin", "Person")))
                .andExpect(status().isAccepted());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
    }

    @Test
    void accountlessTokensReturnBadRequestForBothPurposes() throws Exception {
        for (var purpose : java.util.List.of("EMAIL_VERIFICATION", "ACCOUNT_ACTIVATION")) {
            var rawToken = "accountless-" + purpose;
            jdbc.update("INSERT INTO auth_token (id, account_id, purpose, token_hash, expires_at, created_at) "
                            + "VALUES (?, NULL, ?, ?, now() + interval '1 hour', now())",
                    UUID.randomUUID(), purpose, tokenHasher.hash(rawToken));
            var route = purpose.equals("EMAIL_VERIFICATION") ? "email-verification" : "account-activation";
            mockMvc.perform(post("/api/v1/auth/" + route + "/confirm").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"" + rawToken + "\",\"password\":\"Strong-passphrase-2026\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Autowired
    private EmailVerificationService emailVerificationService;

    @BeforeEach
    void resetDatabase() {
        jdbc.update("DELETE FROM outbox_event");
        jdbc.update("DELETE FROM auth_token");
        jdbc.update("DELETE FROM user_account");
        jdbc.update("DELETE FROM member");
    }

    @Test
    void csrfEndpointProvidesARequestToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"));
    }

    @Test
    void registrationRequiresCsrf() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationJson()))
                .andExpect(status().isForbidden());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isZero();
    }

    @Test
    void validRegistrationReturnsTheSameAcceptedReceiptUsedForDuplicateRequests() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationJson()))
                .andExpect(status().isAccepted())
                .andExpect(content().json("{\"status\":\"ACCEPTED\"}"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationJson()))
                .andExpect(status().isAccepted())
                .andExpect(content().json("{\"status\":\"ACCEPTED\"}"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isEqualTo(1);
    }

    @Test
    void invalidRegistrationReturnsBadRequestWithoutLeakingValidationDetails() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"","lastName":"Martin","birthDate":"2100-01-01",
                                 "email":"not-an-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid request"));
    }

    @Test
    void missingBirthDateReturnsBadRequestInsteadOfAnInternalError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Alice","lastName":"Martin",
                                 "email":"parent@example.org","password":"Strong-passphrase-2026"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));
    }

    @Test
    void emailVerificationIsSingleUseAndEnablesOnlyTheAccount() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationJson()))
                .andExpect(status().isAccepted());

        var tokenId = jdbc.queryForObject("SELECT id FROM auth_token", UUID.class);
        var accountId = jdbc.queryForObject("SELECT account_id FROM auth_token", UUID.class);
        var purpose = jdbc.queryForObject("SELECT purpose FROM auth_token", String.class);
        var rawToken = tokenHasher.rawToken(tokenId, accountId, purpose);
        mockMvc.perform(post("/api/v1/auth/email-verification/confirm")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken + "\"}"))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT enabled FROM user_account", Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("SELECT email_verified_at IS NOT NULL FROM user_account", Boolean.class))
                .isTrue();
        assertThat(jdbc.queryForObject("SELECT validation_status FROM member", String.class)).isEqualTo("PENDING");
        assertThat(jdbc.queryForObject("SELECT consumed_at IS NOT NULL FROM auth_token", Boolean.class)).isTrue();

        mockMvc.perform(post("/api/v1/auth/email-verification/confirm")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void concurrentVerificationConsumesTheTokenExactlyOnce() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationJson()))
                .andExpect(status().isAccepted());

        var tokenId = jdbc.queryForObject("SELECT id FROM auth_token", UUID.class);
        var accountId = jdbc.queryForObject("SELECT account_id FROM auth_token", UUID.class);
        var purpose = jdbc.queryForObject("SELECT purpose FROM auth_token", String.class);
        var rawToken = tokenHasher.rawToken(tokenId, accountId, purpose);
        var start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> confirmAfter(start, rawToken));
            var second = executor.submit(() -> confirmAfter(start, rawToken));
            start.countDown();

            assertThat(java.util.List.of(first.get(), second.get()))
                    .containsExactlyInAnyOrder(true, false);
        }
        assertThat(jdbc.queryForObject("SELECT consumed_at IS NOT NULL FROM auth_token", Boolean.class)).isTrue();
    }

    private boolean confirmAfter(CountDownLatch start, String rawToken) throws InterruptedException {
        start.await();
        try {
            emailVerificationService.confirm(rawToken);
            return true;
        } catch (InvalidAuthTokenException exception) {
            return false;
        }
    }

    @Test
    void clubPrecreatedAccountCanBeActivatedBySingleUseInvitation() throws Exception {
        var memberId = UUID.randomUUID();
        var accountId = UUID.randomUUID();
        var rawToken = "club-invitation-token";
        jdbc.update(
                """
                INSERT INTO member (
                    id, first_name, last_name, normalized_first_name, normalized_last_name,
                    birth_date, email, status, validation_status, origin, created_at, updated_at
                ) VALUES (?, 'Alice', 'Martin', 'alice', 'martin', '1987-04-12',
                    'parent@example.org', 'ACTIVE', 'VERIFIED', 'STAFF', now(), now())
                """,
                memberId);
        jdbc.update(
                """
                INSERT INTO user_account (id, member_id, email, password_hash, enabled, created_at)
                VALUES (?, ?, 'parent@example.org', 'invitation-pending', false, now())
                """,
                accountId,
                memberId);
        jdbc.update(
                """
                INSERT INTO auth_token (id, account_id, purpose, token_hash, expires_at, created_at)
                VALUES (?, ?, 'ACCOUNT_ACTIVATION', ?, now() + interval '24 hours', now())
                """,
                UUID.randomUUID(),
                accountId,
                tokenHasher.hash(rawToken));

        mockMvc.perform(post("/api/v1/auth/account-activation/confirm")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"club-invitation-token","password":"New-passphrase-2026"}
                                """))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT enabled FROM user_account", Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("SELECT email_verified_at IS NOT NULL FROM user_account", Boolean.class))
                .isTrue();
        assertThat(passwordEncoder.matches(
                        "New-passphrase-2026",
                        jdbc.queryForObject("SELECT password_hash FROM user_account", String.class)))
                .isTrue();
        assertThat(jdbc.queryForObject("SELECT validation_status FROM member", String.class)).isEqualTo("VERIFIED");

        mockMvc.perform(post("/api/v1/auth/account-activation/confirm")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"club-invitation-token","password":"Other-passphrase-2026"}
                                """))
                .andExpect(status().isBadRequest());
    }

    private String validRegistrationJson() {
        return """
                {"firstName":"Alice","lastName":"Martin","birthDate":"1987-04-12",
                 "email":"parent@example.org","password":"Strong-passphrase-2026"}
                """;
    }

}
