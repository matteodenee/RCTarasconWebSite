package fr.rctarascon.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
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
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RecordingSender sender;

    @Autowired
    private TokenHasher tokenHasher;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void resetDatabase() {
        jdbc.update("DELETE FROM auth_token");
        jdbc.update("DELETE FROM user_account");
        jdbc.update("DELETE FROM member");
        sender.tokens.clear();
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
    void emailVerificationIsSingleUseAndEnablesOnlyTheAccount() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationJson()))
                .andExpect(status().isAccepted());

        var rawToken = sender.tokens.getFirst();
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

    @TestConfiguration
    static class SenderConfiguration {

        @Bean
        @Primary
        RecordingSender recordingSender() {
            return new RecordingSender();
        }
    }

    static final class RecordingSender implements VerificationMessageSender {
        private final List<String> tokens = new ArrayList<>();

        @Override
        public void sendVerification(String email, String rawToken) {
            tokens.add(rawToken);
        }

        @Override
        public void sendClubAssistance(String email) {}
    }
}
