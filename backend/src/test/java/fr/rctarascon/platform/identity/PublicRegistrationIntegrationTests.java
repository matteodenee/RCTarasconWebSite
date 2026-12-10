package fr.rctarascon.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.rctarascon.platform.identity.PublicRegistrationService.RegisterAccountCommand;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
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
    }

    @Autowired
    private PublicRegistrationService registrationService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RecordingVerificationMessageSender messageSender;

    @BeforeEach
    void resetDatabase() {
        jdbc.update("DELETE FROM auth_token");
        jdbc.update("DELETE FROM user_account");
        jdbc.update("DELETE FROM member");
        messageSender.reset();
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

        assertThat(messageSender.verificationTokens).hasSize(1);
        var rawToken = messageSender.verificationTokens.getFirst().token();
        assertThat(rawToken).isNotBlank();
        assertThat(jdbc.queryForObject("SELECT token_hash FROM auth_token", String.class))
                .doesNotContain(rawToken);
        assertThat(jdbc.queryForObject("SELECT purpose FROM auth_token", String.class))
                .isEqualTo("EMAIL_VERIFICATION");
    }

    @Test
    void repeatedRegistrationWithSameNormalizedEmailCreatesNoDuplicate() {
        var request = command("parent@example.org", "Alice", "Martin", "Strong-passphrase-2026");

        registrationService.register(request);
        registrationService.register(command(" PARENT@EXAMPLE.ORG ", "Alice", "Martin", "Another-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auth_token", Long.class)).isEqualTo(1);
    }

    @Test
    void existingMemberContactEmailBlocksAutomaticCreationAndLinking() {
        insertExistingMember("Existing", "Member", LocalDate.of(1987, 4, 12), "parent@example.org");

        registrationService.register(command("parent@example.org", "Alice", "Martin", "Strong-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isZero();
        assertThat(messageSender.assistanceEmails).containsExactly("parent@example.org");
    }

    @Test
    void existingNameAndBirthDateBlocksAutomaticCreationAndLinking() {
        insertExistingMember("Alice", "Martin", LocalDate.of(1987, 4, 12), "old@example.org");

        registrationService.register(command("new@example.org", "  ALICE ", "Martin", "Strong-passphrase-2026"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isZero();
        assertThat(messageSender.assistanceEmails).containsExactly("new@example.org");
    }

    @Test
    void messageFailureRollsBackMemberAccountAndTokenTogether() {
        messageSender.failVerification = true;

        assertThatThrownBy(() -> registrationService.register(
                        command("parent@example.org", "Alice", "Martin", "Strong-passphrase-2026")))
                .isInstanceOf(VerificationDeliveryException.class);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_account", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM auth_token", Long.class)).isZero();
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

    @TestConfiguration
    static class SenderConfiguration {

        @Bean
        @Primary
        RecordingVerificationMessageSender recordingVerificationMessageSender() {
            return new RecordingVerificationMessageSender();
        }
    }

    static final class RecordingVerificationMessageSender implements VerificationMessageSender {
        private final List<VerificationMessage> verificationTokens = new ArrayList<>();
        private final List<String> assistanceEmails = new ArrayList<>();
        private boolean failVerification;

        @Override
        public void sendVerification(String email, String rawToken) {
            if (failVerification) {
                throw new VerificationDeliveryException("Test delivery failure");
            }
            verificationTokens.add(new VerificationMessage(email, rawToken));
        }

        @Override
        public void sendClubAssistance(String email) {
            assistanceEmails.add(email);
        }

        void reset() {
            verificationTokens.clear();
            assistanceEmails.clear();
            failVerification = false;
        }
    }

    private record VerificationMessage(String email, String token) {}
}
