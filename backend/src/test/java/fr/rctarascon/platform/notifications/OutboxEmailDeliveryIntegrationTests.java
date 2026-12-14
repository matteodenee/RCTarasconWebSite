package fr.rctarascon.platform.notifications;

import static org.assertj.core.api.Assertions.assertThat;

import fr.rctarascon.platform.identity.PublicRegistrationService;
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
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
class OutboxEmailDeliveryIntegrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("rct_platform")
            .withUsername("rct_test")
            .withPassword("rct_test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.notifications.delivery-delay-ms", () -> "3600000");
    }

    @Autowired
    private PublicRegistrationService registration;

    @Autowired
    private OutboxEmailDelivery delivery;

    @Autowired
    private RecordingMailSender mailSender;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        jdbc.update("DELETE FROM outbox_event");
        jdbc.update("DELETE FROM auth_token");
        jdbc.update("DELETE FROM user_account");
        jdbc.update("DELETE FROM member");
        mailSender.messages.clear();
        mailSender.fail = false;
    }

    @Test
    void queuedVerificationIsDeliveredAfterCommitWithoutPuttingTheTokenInTheQueryString() {
        registration.register(new RegisterAccountCommand(
                "Alice",
                "Martin",
                LocalDate.of(1987, 4, 12),
                "parent@example.org",
                "Strong-passphrase-2026"));

        delivery.deliverNext();

        assertThat(mailSender.messages).hasSize(1);
        var message = mailSender.messages.getFirst();
        assertThat(message.getTo()).containsExactly("parent@example.org");
        assertThat(message.getText()).contains("/verification-email#token=").doesNotContain("?token=");
        assertThat(jdbc.queryForObject("SELECT status FROM outbox_event", String.class)).isEqualTo("PROCESSED");
    }

    @Test
    void deliveryFailureIsRetriedWithoutPersistingPrivateErrorDetails() {
        registration.register(new RegisterAccountCommand(
                "Alice", "Martin", LocalDate.of(1987, 4, 12),
                "parent@example.org", "Strong-passphrase-2026"));
        mailSender.fail = true;
        delivery.deliverNext();
        assertThat(jdbc.queryForObject("SELECT status FROM outbox_event", String.class)).isEqualTo("FAILED");
        assertThat(jdbc.queryForObject("SELECT last_error FROM outbox_event", String.class))
                .isEqualTo("MailSendException");
        mailSender.fail = false;
        jdbc.update("UPDATE outbox_event SET next_attempt_at = CURRENT_TIMESTAMP");
        delivery.deliverNext();
        delivery.deliverNext();
        assertThat(mailSender.messages).hasSize(1);
        assertThat(jdbc.queryForObject("SELECT attempt_count FROM outbox_event", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT status FROM outbox_event", String.class)).isEqualTo("PROCESSED");
    }

    @Test
    void expiredVerificationLinkIsNeverSent() {
        registration.register(new RegisterAccountCommand(
                "Alice", "Martin", LocalDate.of(1987, 4, 12),
                "parent@example.org", "Strong-passphrase-2026"));
        jdbc.update("UPDATE auth_token SET expires_at = now() - interval '1 second'");
        delivery.deliverNext();
        assertThat(mailSender.messages).isEmpty();
    }

    @Test
    void deliveryStopsAfterEightFailedAttempts() {
        registration.register(new RegisterAccountCommand(
                "Alice", "Martin", LocalDate.of(1987, 4, 12),
                "parent@example.org", "Strong-passphrase-2026"));
        mailSender.fail = true;
        for (int attempt = 0; attempt < 10; attempt++) {
            jdbc.update("UPDATE outbox_event SET next_attempt_at = CURRENT_TIMESTAMP");
            delivery.deliverNext();
        }
        assertThat(jdbc.queryForObject("SELECT attempt_count FROM outbox_event", Integer.class)).isEqualTo(8);
        assertThat(mailSender.messages).isEmpty();
    }

    @TestConfiguration
    static class MailConfiguration {

        @Bean
        @Primary
        RecordingMailSender recordingMailSender() {
            return new RecordingMailSender();
        }
    }

    static final class RecordingMailSender extends JavaMailSenderImpl {
        private boolean fail;
        private final List<SimpleMailMessage> messages = new ArrayList<>();

        @Override
        public void send(SimpleMailMessage... simpleMessages) {
            if (fail) throw new org.springframework.mail.MailSendException("Private recipient parent@example.org and token");
            messages.addAll(List.of(simpleMessages));
        }
    }
}
