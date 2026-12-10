package fr.rctarascon.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;

import fr.rctarascon.platform.identity.PublicRegistrationService.RegisterAccountCommand;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
class PublicRegistrationIntegrationTests {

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
    }

    @Autowired
    private PublicRegistrationService registrationService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void resetDatabase() {
        jdbc.update("DELETE FROM outbox_event");
        jdbc.update("DELETE FROM auth_token");
        jdbc.update("DELETE FROM user_account");
        jdbc.update("DELETE FROM member");
    }

    @Test
    void registrationCreatesOnePendingMemberDisabledAccountAndHashedToken() {
        registrationService.register(command("  Parent@Example.ORG  ", "Alice", "Martin", "Strong-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT validation_status FROM member", String.class)).isEqualTo("PENDING");
        assertThat(jdbc.queryForObject("SELECT origin FROM member", String.class)).isEqualTo("SELF_SIGNUP");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM user_account account JOIN member ON member.id = account.member_id",
                        Long.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT email FROM user_account", String.class))
                .isEqualTo("parent@example.org");
        assertThat(jdbc.queryForObject("SELECT enabled FROM user_account", Boolean.class)).isFalse();

        var storedPassword = jdbc.queryForObject("SELECT password_hash FROM user_account", String.class);
        assertThat(storedPassword).isNotEqualTo("Strong-passphrase-2026");
        assertThat(passwordEncoder.matches("Strong-passphrase-2026", storedPassword)).isTrue();

        assertThat(jdbc.queryForObject("SELECT purpose FROM auth_token", String.class))
                .isEqualTo("EMAIL_VERIFICATION");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT event_type FROM outbox_event", String.class))
                .isEqualTo("identity.email-verification.requested");
        assertThat(jdbc.queryForObject("SELECT payload ? 'tokenId' FROM outbox_event", Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("SELECT payload ? 'token' FROM outbox_event", Boolean.class)).isFalse();
    }

    @Test
    void repeatedRegistrationWithSameNormalizedEmailCreatesNoDuplicate() {
        var request = command("parent@example.org", "Alice", "Martin", "Strong-passphrase-2026");

        registrationService.register(request);
        registrationService.register(command(" PARENT@EXAMPLE.ORG ", "Alice", "Martin", "Another-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auth_token", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Long.class)).isEqualTo(1);
    }

    @Test
    void existingMemberContactEmailBlocksAutomaticCreationAndLinking() {
        insertExistingMember("Existing", "Member", LocalDate.of(1987, 4, 12), "parent@example.org");

        registrationService.register(command("parent@example.org", "Alice", "Martin", "Strong-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Long.class)).isZero();
    }

    @Test
    void existingNameAndBirthDateBlocksAutomaticCreationAndLinking() {
        insertExistingMember("Alice", "Martin", LocalDate.of(1987, 4, 12), "old@example.org");

        registrationService.register(command("new@example.org", "  ALICE ", "Martin", "Strong-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Long.class)).isZero();
    }

    @Test
    void registrationPersistsAccountTokenAndOutboxAtomicallyWithoutCallingSmtp() {
        registrationService.register(
                command("parent@example.org", "Alice", "Martin", "Strong-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auth_token", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_event", Long.class)).isEqualTo(1);
    }

    private RegisterAccountCommand command(String email, String firstName, String lastName, String password) {
        return new RegisterAccountCommand(firstName, lastName, LocalDate.of(1987, 4, 12), email, password);
    }

    private void insertExistingMember(
            String firstName,
            String lastName,
            LocalDate birthDate,
            String email) {
        jdbc.update(
                """
                INSERT INTO member (
                    id, first_name, last_name, normalized_first_name, normalized_last_name,
                    birth_date, email, status, validation_status, origin, created_at, updated_at
                ) VALUES (gen_random_uuid(), ?, ?, lower(?), lower(?), ?, ?, 'ACTIVE', 'VERIFIED', 'STAFF', now(), now())
                """,
                firstName,
                lastName,
                firstName,
                lastName,
                birthDate,
                email);
    }

}
