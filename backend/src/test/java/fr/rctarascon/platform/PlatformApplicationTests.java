package fr.rctarascon.platform;

import fr.rctarascon.platform.organization.internal.infrastructure.ClubFunctionRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.TeamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
})
class PlatformApplicationTests {

    @MockitoBean
    private SeasonRepository seasonRepository;

    @MockitoBean
    private TeamRepository teamRepository;

    @MockitoBean
    private SeasonTeamRepository seasonTeamRepository;

    @MockitoBean
    private ClubFunctionRepository clubFunctionRepository;

    @Test
    void applicationContextStartsWithoutExternalInfrastructure() {
    }
}
