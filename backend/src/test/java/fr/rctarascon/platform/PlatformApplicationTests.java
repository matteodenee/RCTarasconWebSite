package fr.rctarascon.platform;

import fr.rctarascon.platform.identity.PublicRegistrationService;
import fr.rctarascon.platform.identity.EmailVerificationService;
import fr.rctarascon.platform.identity.AccountActivationService;
import fr.rctarascon.platform.members.api.MemberRegistration;
import fr.rctarascon.platform.organization.internal.infrastructure.ClubFunctionRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.TeamRepository;
import fr.rctarascon.platform.website.internal.infrastructure.NewsPostRepository;
import fr.rctarascon.platform.website.internal.infrastructure.PartnerRepository;
import fr.rctarascon.platform.website.internal.infrastructure.SiteSettingsRepository;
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
    private fr.rctarascon.platform.shared.security.StaffAuthorization staffAuthorization;

    @MockitoBean
    private fr.rctarascon.platform.identity.AdministrativeRolesService administrativeRolesService;

    @MockitoBean
    private fr.rctarascon.platform.identity.AccountSessions accountSessions;

    @MockitoBean
    private fr.rctarascon.platform.members.api.MemberAccess memberAccess;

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
    @MockitoBean
    private SeasonRepository seasonRepository;

    @MockitoBean
    private TeamRepository teamRepository;

    @MockitoBean
    private SeasonTeamRepository seasonTeamRepository;

    @MockitoBean
    private ClubFunctionRepository clubFunctionRepository;

    @MockitoBean
    private SiteSettingsRepository siteSettingsRepository;

    @MockitoBean
    private NewsPostRepository newsPostRepository;

    @MockitoBean
    private PartnerRepository partnerRepository;

    @Test
    void applicationContextStartsWithoutExternalInfrastructure() {
    }
}
