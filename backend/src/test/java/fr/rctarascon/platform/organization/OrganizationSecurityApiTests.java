package fr.rctarascon.platform.organization;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.rctarascon.platform.organization.internal.application.ClubFunctionService;
import fr.rctarascon.platform.organization.internal.application.SeasonService;
import fr.rctarascon.platform.organization.internal.application.SeasonTeamService;
import fr.rctarascon.platform.organization.internal.application.TeamService;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = "app.notifications.delivery-enabled=false")
@AutoConfigureMockMvc
@Testcontainers
class OrganizationSecurityApiTests {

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
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("DELETE FROM season_team");
        jdbcTemplate.execute("DELETE FROM season");
        jdbcTemplate.execute("DELETE FROM team");
        jdbcTemplate.execute("DELETE FROM club_function");
    }

    @Test
    void publicEndpointsAreAccessibleAnonymouslyAndHideInactiveEntries() throws Exception {
        mockMvc.perform(get("/api/v1/seasons/current"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        var season = seasonService.createSeason(
                "2026-2027", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30), null, null);
        seasonService.activateSeason(season.id(), false);

        var activeTeam = teamService.createTeam("U14", "Minimes");
        var inactiveTeam = teamService.createTeam("Anciens", null);
        teamService.updateTeam(inactiveTeam.id(), null, null, false);
        seasonTeamService.addTeamToSeason(season.id(), activeTeam.id(), 2012, 2013);

        mockMvc.perform(get("/api/v1/seasons/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("2026-2027"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").doesNotExist());

        // Anonymous cannot see inactive teams even with includeInactive=true; schema is always TeamResponse
        mockMvc.perform(get("/api/v1/teams").param("includeInactive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(activeTeam.id().toString()))
                .andExpect(jsonPath("$[0].name").value("U14"))
                .andExpect(jsonPath("$[0].seasonTeamId").doesNotExist());

        // Secretary sees inactive teams when includeInactive=true
        mockMvc.perform(get("/api/v1/teams")
                        .param("includeInactive", "true")
                        .with(user("sec").roles("SECRETARY")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].seasonTeamId").doesNotExist());

        // Public season-scoped teams endpoint with birthYear filter returns SeasonTeamResponse
        mockMvc.perform(get("/api/v1/seasons/{seasonId}/teams", season.id())
                        .param("birthYear", "2012"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].seasonTeamId").exists())
                .andExpect(jsonPath("$[0].teamId").value(activeTeam.id().toString()))
                .andExpect(jsonPath("$[0].name").value("U14"));
    }

    @Test
    void authenticatedReadEndpointsRejectAnonymousAndRestrictAuditFieldsByRole() throws Exception {
        seasonService.createSeason(
                "2026-2027", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30), null, null);
        var activeFn = clubFunctionService.createClubFunction("Benevole", null);
        var inactiveFn = clubFunctionService.createClubFunction("Ancienne", null);
        clubFunctionService.updateClubFunction(inactiveFn.id(), null, null, false);

        mockMvc.perform(get("/api/v1/seasons")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/club-functions")).andExpect(status().isUnauthorized());

        // ROLE_USER gets 200 with minimal fields (no createdAt/updatedAt)
        mockMvc.perform(get("/api/v1/seasons").with(user("member").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("2026-2027"))
                .andExpect(jsonPath("$[0].createdAt").doesNotExist());

        // ROLE_SECRETARY gets 200 with audit timestamps
        mockMvc.perform(get("/api/v1/seasons").with(user("sec").roles("SECRETARY")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].createdAt").exists())
                .andExpect(jsonPath("$[0].updatedAt").exists());

        // ROLE_USER / ROLE_SECRETARY only see active club functions
        mockMvc.perform(get("/api/v1/club-functions")
                        .param("includeInactive", "true")
                        .with(user("sec").roles("SECRETARY")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(activeFn.id().toString()));

        // ROLE_DIRECTOR sees inactive club functions when includeInactive=true
        mockMvc.perform(get("/api/v1/club-functions")
                        .param("includeInactive", "true")
                        .with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void writeEndpointsRequireDirectorRoleAndCsrfAndReturnProblemDetailsOnErrors() throws Exception {
        var season = seasonService.createSeason(
                "2025-2026", LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30), null, null);
        var team = teamService.createTeam("U16", "Cadets");
        var assoc = seasonTeamService.addTeamToSeason(season.id(), team.id(), 2010, 2011);
        var fn = clubFunctionService.createClubFunction("Joueur", null);

        String seasonPayload = """
                {"name":"2026-2027","startDate":"2026-09-01","endDate":"2027-06-30"}
                """;
        String teamPayload = """
                {"name":"U18","description":"Juniors"}
                """;
        String seasonTeamPayload = """
                {"teamId":"%s","birthYearMin":2008,"birthYearMax":2009}
                """.formatted(team.id());
        String fnPayload = """
                {"name":"Dirigeant","description":"Bureau"}
                """;

        // Anonymous -> 401
        mockMvc.perform(post("/api/v1/seasons").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(seasonPayload))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/teams").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(teamPayload))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/seasons/{id}/teams", season.id())
                        .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(seasonTeamPayload))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/club-functions").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(fnPayload))
                .andExpect(status().isUnauthorized());

        // ROLE_USER & ROLE_SECRETARY -> 403 on all writes
        for (String role : new String[]{"USER", "SECRETARY"}) {
            mockMvc.perform(post("/api/v1/seasons").with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content(seasonPayload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/v1/seasons/{id}", season.id()).with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INTERSEASON\"}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/seasons/{id}/activate", season.id()).with(csrf()).with(user("u").roles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/seasons/{id}/archive", season.id()).with(csrf()).with(user("u").roles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/teams").with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content(teamPayload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/v1/teams/{id}", team.id()).with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/seasons/{id}/teams", season.id()).with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content(seasonTeamPayload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/v1/season-teams/{id}", assoc.seasonTeamId()).with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/club-functions").with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content(fnPayload))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/v1/club-functions/{id}", fn.id()).with(csrf()).with(user("u").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                    .andExpect(status().isForbidden());
        }

        // ROLE_DIRECTOR -> 201/200 and CSRF required
        mockMvc.perform(post("/api/v1/teams").with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(teamPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/seasons").with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(seasonPayload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PREPARATION"));

        mockMvc.perform(post("/api/v1/teams").with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(teamPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("U18"));

        mockMvc.perform(post("/api/v1/club-functions").with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(fnPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Dirigeant"));

        // Clear birthYearMax explicitly on season-team via PATCH while keeping birthYearMin
        mockMvc.perform(patch("/api/v1/season-teams/{id}", assoc.seasonTeamId())
                        .with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"birthYearMax\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.birthYearMin").value(2010))
                .andExpect(jsonPath("$.birthYearMax").doesNotExist());

        // 400 validation / invalid range -> application/problem+json (never 422)
        mockMvc.perform(post("/api/v1/seasons").with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"2027-2028\",\"startDate\":\"2027-09-01\",\"endDate\":\"2027-08-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(status().is(not(422)))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        // 404 unknown resource -> application/problem+json
        mockMvc.perform(patch("/api/v1/teams/{id}", UUID.randomUUID()).with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\"}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        // 409 duplicate name (case-insensitive) -> application/problem+json
        mockMvc.perform(post("/api/v1/teams").with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  u18  \"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));

        // 409 direct PATCH to ACTIVE + atomic activate replacement flow
        mockMvc.perform(patch("/api/v1/seasons/{id}", season.id()).with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(post("/api/v1/seasons/{id}/activate", season.id())
                        .with(csrf()).with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Activating second season without confirmReplaceActive -> 409, with confirmReplaceActive=true -> 200
        var season2 = seasonService.listSeasons().stream()
                .filter(s -> s.name().equals("2026-2027"))
                .findFirst()
                .orElseThrow();
        mockMvc.perform(post("/api/v1/seasons/{id}/activate", season2.id())
                        .with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmReplaceActive\":false}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(post("/api/v1/seasons/{id}/activate", season2.id())
                        .with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmReplaceActive\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(post("/api/v1/seasons/{id}/archive", season2.id())
                        .with(csrf()).with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        // Associating team to archived season -> 409
        mockMvc.perform(post("/api/v1/seasons/{id}/teams", season2.id())
                        .with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(seasonTeamPayload))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        // Update team and club function as DIRECTOR
        mockMvc.perform(patch("/api/v1/teams/{id}", team.id())
                        .with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"U16 Elite\",\"description\":\"\",\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("U16 Elite"))
                .andExpect(jsonPath("$.description").doesNotExist())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(patch("/api/v1/club-functions/{id}", fn.id())
                        .with(csrf()).with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Joueur Licencie\",\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Joueur Licencie"))
                .andExpect(jsonPath("$.active").value(false));
    }
}
