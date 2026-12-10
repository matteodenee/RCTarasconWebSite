package fr.rctarascon.platform.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.rctarascon.platform.organization.internal.infrastructure.ClubFunctionRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.TeamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
})
@AutoConfigureMockMvc
class HealthEndpointSecurityTests {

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
