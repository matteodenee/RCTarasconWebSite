package fr.rctarascon.platform;

import fr.rctarascon.platform.identity.PublicRegistrationService;
import fr.rctarascon.platform.identity.EmailVerificationService;
import fr.rctarascon.platform.identity.AccountActivationService;
import fr.rctarascon.platform.members.api.MemberRegistration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
        "management.health.mail.enabled=false",
        "app.notifications.delivery-enabled=false"
})
class PlatformApplicationTests {

    @MockitoBean
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @MockitoBean(name = "identityOutboxMessageHandler")
    private fr.rctarascon.platform.notifications.api.OutboxMessageHandler identityOutboxMessageHandler;

    @MockitoBean
    private PublicRegistrationService publicRegistrationService;

    @MockitoBean
    private MemberRegistration memberRegistration;

    @MockitoBean
    private EmailVerificationService emailVerificationService;

    @MockitoBean
    private AccountActivationService accountActivationService;

    @Test
    void applicationContextStartsWithoutExternalInfrastructure() {
    }
}
