package fr.rctarascon.platform.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.rctarascon.platform.audit.api.AuditTrail;
import fr.rctarascon.platform.organization.api.OrganizationQueryApi;
import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.api.SeasonSummary;
import fr.rctarascon.platform.organization.api.SeasonTeamSummary;
import fr.rctarascon.platform.organization.internal.application.ClubFunctionService;
import fr.rctarascon.platform.organization.internal.application.SeasonService;
import fr.rctarascon.platform.organization.internal.application.SeasonTeamService;
import fr.rctarascon.platform.organization.internal.application.TeamService;
import fr.rctarascon.platform.shared.security.AuthenticatedAccount;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import java.sql.DriverManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = "app.notifications.delivery-enabled=false")
@AutoConfigureMockMvc
@Testcontainers
class OrganizationPostgresIntegrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("rct_platform")
            .withUsername("rct_test")
            .withPassword("rct_test");

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SeasonService seasonService;

    @Autowired
    private TeamService teamService;

    @Autowired
    private SeasonTeamService seasonTeamService;

    @Autowired
    private ClubFunctionService clubFunctionService;

    @Autowired
    private OrganizationQueryApi organizationQueryApi;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AuditTrail auditTrail;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("DELETE FROM season_team");
        jdbcTemplate.execute("DELETE FROM season");
        jdbcTemplate.execute("DELETE FROM team");
        jdbcTemplate.execute("DELETE FROM club_function");
        reset(auditTrail);
    }

    @Test
    void flywayAutoConfigurationAppliesMigrationsAtStartup() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class);

        assertThat(versions).contains("20261208143000", "20261210094500");
    }

    @Test
    void auditEventsCaptureTypedActorAccountIdFromEmailAuthenticatedPrincipal() throws Exception {
        var season = seasonService.createSeason(
                "2026-2027", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30), null, null);
        UUID expectedAccountId = UUID.randomUUID();
        TestDirectorPrincipal principal = new TestDirectorPrincipal(expectedAccountId, "director@rctarascon.fr");
        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        mockMvc.perform(post("/api/v1/seasons/{id}/activate", season.id())
                        .with(csrf())
                        .with(authentication(auth)))
                .andExpect(status().isOk());

        verify(auditTrail).record(argThat(event ->
                "SEASON_ACTIVATED".equals(event.action())
                        && season.id().equals(event.resourceId())
                        && expectedAccountId.equals(event.actorAccountId())));

        reset(auditTrail);

        mockMvc.perform(post("/api/v1/seasons/{id}/archive", season.id())
                        .with(csrf())
                        .with(authentication(auth)))
                .andExpect(status().isOk());

        verify(auditTrail).record(argThat(event ->
                "SEASON_ARCHIVED".equals(event.action())
                        && season.id().equals(event.resourceId())
                        && expectedAccountId.equals(event.actorAccountId())));
    }

    private record TestDirectorPrincipal(UUID accountId, String email)
            implements UserDetails, AuthenticatedAccount {

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            return List.of(new SimpleGrantedAuthority("ROLE_DIRECTOR"));
        }

        @Override
        public String getPassword() {
            return "n/a";
        }

        @Override
        public String getUsername() {
            return email;
        }
    }

    @Test
    void postgresSchemaEnforcesReferentialConstraints() throws Exception {
        var s1 = seasonService.createSeason(
                "2025-2026", LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30), null, null);
        var s2 = seasonService.createSeason(
                "2026-2027", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30), null, null);
        seasonService.activateSeason(s1.id(), false);

        var team = teamService.createTeam("Seniors A", "Equipe fanion");
        var function = clubFunctionService.createClubFunction("Entraineur", "Coach");
        seasonTeamService.addTeamToSeason(s1.id(), team.id(), 1990, 2006);

        try (var connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            // uq_season_single_active
            try (var stmt = connection.prepareStatement(
                    "UPDATE season SET status = 'ACTIVE' WHERE id = ?")) {
                stmt.setObject(1, s2.id());
                assertThatThrownBy(stmt::executeUpdate)
                        .hasMessageContaining("uq_season_single_active");
            }

            // uq_team_name_lower
            try (var stmt = connection.prepareStatement(
                    "INSERT INTO team (id, name, active, created_at, updated_at) VALUES (?, ?, true, now(), now())")) {
                stmt.setObject(1, UUID.randomUUID());
                stmt.setString(2, "seniors a");
                assertThatThrownBy(stmt::executeUpdate)
                        .hasMessageContaining("uq_team_name_lower");
            }

            // uq_club_function_name_lower
            try (var stmt = connection.prepareStatement(
                    "INSERT INTO club_function (id, name, active, created_at, updated_at) VALUES (?, ?, true, now(), now())")) {
                stmt.setObject(1, UUID.randomUUID());
                stmt.setString(2, "ENTRAINEUR");
                assertThatThrownBy(stmt::executeUpdate)
                        .hasMessageContaining("uq_club_function_name_lower");
            }

            // UNIQUE (season_id, team_id)
            try (var stmt = connection.prepareStatement(
                    "INSERT INTO season_team (id, season_id, team_id, active, created_at, updated_at) VALUES (?, ?, ?, true, now(), now())")) {
                stmt.setObject(1, UUID.randomUUID());
                stmt.setObject(2, s1.id());
                stmt.setObject(3, team.id());
                assertThatThrownBy(stmt::executeUpdate)
                        .hasMessageContaining("uq_season_team_season_team");
            }

            // CHECK (birth_year_min <= birth_year_max)
            try (var stmt = connection.prepareStatement(
                    "INSERT INTO season_team (id, season_id, team_id, birth_year_min, birth_year_max, active, created_at, updated_at) VALUES (?, ?, ?, 2015, 2010, true, now(), now())")) {
                stmt.setObject(1, UUID.randomUUID());
                stmt.setObject(2, s2.id());
                stmt.setObject(3, team.id());
                assertThatThrownBy(stmt::executeUpdate)
                        .hasMessageContaining("chk_season_team_birth_year_order");
            }
        }

        assertThat(organizationQueryApi.findClubFunctionById(function.id())).isPresent();
        assertThat(Instant.now()).isNotNull();
    }

    @Test
    void atomicActivationRequiresConfirmationArchivesPreviousPreservesHistoryAndAudits() {
        var oldSeason = seasonService.createSeason(
                "2025-2026", LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30), null, null);
        var u14 = teamService.createTeam("U14", null);
        var oldAssoc = seasonTeamService.addTeamToSeason(oldSeason.id(), u14.id(), 2012, 2013);

        seasonService.activateSeason(oldSeason.id(), false);
        verify(auditTrail, times(1)).record(argThat(event ->
                "SEASON_ACTIVATED".equals(event.action()) && oldSeason.id().equals(event.resourceId())));
        reset(auditTrail);

        var nextSeason = seasonService.createSeason(
                "2026-2027", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30), oldSeason.id(), 1);

        // Without confirmation -> 409 conflict and no audit event
        assertThatThrownBy(() -> seasonService.activateSeason(nextSeason.id(), false))
                .isInstanceOf(BusinessConflictException.class);
        verifyNoInteractions(auditTrail);
        assertThat(organizationQueryApi.findActiveSeason())
                .map(SeasonSummary::id)
                .contains(oldSeason.id());

        // With confirmation -> atomically archives oldSeason and activates nextSeason
        var activated = seasonService.activateSeason(nextSeason.id(), true);
        assertThat(activated.status()).isEqualTo(SeasonStatus.ACTIVE);

        assertThat(organizationQueryApi.findSeasonById(oldSeason.id()))
                .get()
                .extracting(SeasonSummary::status)
                .isEqualTo(SeasonStatus.ARCHIVED);
        assertThat(organizationQueryApi.findActiveSeason())
                .map(SeasonSummary::id)
                .contains(nextSeason.id());

        // Historical season_team association on archived season is preserved
        assertThat(organizationQueryApi.findSeasonTeamById(oldAssoc.seasonTeamId())).isPresent();

        // Copied season_team has shifted birth years and is eligible for 2013/2014
        List<SeasonTeamSummary> eligible2013 = organizationQueryApi.findEligibleSeasonTeams(nextSeason.id(), 2013);
        assertThat(eligible2013)
                .hasSize(1)
                .first()
                .satisfies(st -> {
                    assertThat(st.teamName()).isEqualTo("U14");
                    assertThat(st.birthYearMin()).isEqualTo(2013);
                    assertThat(st.birthYearMax()).isEqualTo(2014);
                });

        verify(auditTrail).record(argThat(event ->
                "SEASON_ARCHIVED".equals(event.action()) && oldSeason.id().equals(event.resourceId())));
        verify(auditTrail).record(argThat(event ->
                "SEASON_ACTIVATED".equals(event.action()) && nextSeason.id().equals(event.resourceId())));
    }
}
