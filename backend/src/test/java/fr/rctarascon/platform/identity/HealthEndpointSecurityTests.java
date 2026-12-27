package fr.rctarascon.platform.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.rctarascon.platform.members.api.MemberRegistration;
import fr.rctarascon.platform.organization.internal.infrastructure.ClubFunctionRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.TeamRepository;
import fr.rctarascon.platform.website.internal.infrastructure.NewsPostRepository;
import fr.rctarascon.platform.website.internal.infrastructure.PartnerRepository;
import fr.rctarascon.platform.website.internal.infrastructure.SiteSettingsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
        "management.health.mail.enabled=false",
        "app.notifications.delivery-enabled=false"
})
@AutoConfigureMockMvc
class HealthEndpointSecurityTests {

    @MockitoBean
    private fr.rctarascon.platform.shared.security.StaffAuthorization staffAuthorization;

    @MockitoBean
    private AdministrativeRolesService administrativeRolesService;

    @MockitoBean
    private AccountSessions accountSessions;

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

    @Autowired
    private MockMvc mockMvc;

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
    void healthEndpointIsAvailableWithoutCredentials() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void applicationEndpointsRemainProtectedByDefault() throws Exception {
        mockMvc.perform(get("/api/v1/not-yet-implemented"))
                .andExpect(status().isUnauthorized());
    }
}
