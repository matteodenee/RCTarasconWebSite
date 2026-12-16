package fr.rctarascon.platform.website;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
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
class WebsiteSecurityApiTests {

    private static final String PUBLIC_CACHE = "public, max-age=60, stale-while-revalidate=300";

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
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("DELETE FROM site_settings");
        jdbcTemplate.execute("DELETE FROM news_post");
        jdbcTemplate.execute("DELETE FROM partner");
    }

    @Test
    void publicRoutesAreAccessibleAnonymouslyWithPublicCacheHeaders() throws Exception {
        mockMvc.perform(get("/api/v1/public/site"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/public/news"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE));

        mockMvc.perform(get("/api/v1/public/partners"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE));

        mockMvc.perform(get("/api/v1/public/news/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void adminRoutesEnforceAuthenticationDirectorRoleCsrfAndNoStoreHeaders() throws Exception {
        // Anonymous -> 401
        mockMvc.perform(get("/api/v1/admin/site/draft"))
                .andExpect(status().isUnauthorized());

        // USER and SECRETARY -> 403
        mockMvc.perform(get("/api/v1/admin/site/draft").with(user("member").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/site/draft").with(user("sec").roles("SECRETARY")))
                .andExpect(status().isForbidden());

        // DIRECTOR without CSRF on mutations -> 403
        mockMvc.perform(patch("/api/v1/admin/site/draft")
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clubName":"RC Tarascon"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/news")
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Actu","body":"Texte"}
                                """))
                .andExpect(status().isForbidden());

        // DIRECTOR with CSRF -> 200/201 + Cache-Control: no-store
        mockMvc.perform(get("/api/v1/admin/site/draft").with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")));

        mockMvc.perform(post("/api/v1/admin/news")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Actu","body":"Texte"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(header().exists(HttpHeaders.LOCATION));
    }

    @Test
    void validationAndConflictErrorsReturnProblemJsonWith400And409() throws Exception {
        // 400 on invalid pagination / kind / RGAA alt / unsafe URL
        mockMvc.perform(get("/api/v1/public/news").param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/public/partners").param("kind", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/admin/partners")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sponsor Unsafe",
                                  "kind": "SPONSOR",
                                  "websiteUrl": "http://insecure.example"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/admin/news")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Actu sans alt",
                                  "body": "Contenu",
                                  "imageRef": "/media/pic.jpg"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(patch("/api/v1/admin/site/draft")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clubName": "RC Tarascon",
                                  "publicEmail": "pas-un-email"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        // 409 on publishing missing site draft
        mockMvc.perform(post("/api/v1/admin/site/publish")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
    }
}
