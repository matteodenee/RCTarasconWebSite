package fr.rctarascon.platform.website;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.rctarascon.platform.audit.api.AuditTrail;
import fr.rctarascon.platform.shared.security.AuthenticatedAccount;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = "app.notifications.delivery-enabled=false")
@AutoConfigureMockMvc
@Testcontainers
class WebsitePostgresIntegrationTests {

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

    @MockitoBean
    private AuditTrail auditTrail;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("DELETE FROM site_settings");
        jdbcTemplate.execute("DELETE FROM news_post");
        jdbcTemplate.execute("DELETE FROM partner");
        reset(auditTrail);
    }

    @Test
    void flywayAutoConfigurationAppliesWebsiteMigrationAtStartup() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class);

        assertThat(versions).contains(
                "20261208143000",
                "20261210094500",
                "20261210130741",
                "20261215091734");
    }

    @Test
    void siteDraftPreviewPublishCycleIsolatesPublicViewAndCapturesActorAuditId() throws Exception {
        UUID actorAccountId = UUID.randomUUID();
        TestDirectorPrincipal principal = new TestDirectorPrincipal(actorAccountId, "director@rctarascon.fr");
        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        mockMvc.perform(get("/api/v1/public/site"))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/admin/site/draft")
                        .with(csrf())
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clubName": "RC Tarascon",
                                  "publicEmail": "contact@rctarascon.fr",
                                  "introduction": "Bienvenue au club",
                                  "heroImageRef": "/media/hero.jpg",
                                  "heroImageAlt": "Stade de Tarascon"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasDraft").value(true))
                .andExpect(jsonPath("$.hasPublished").value(false))
                .andExpect(jsonPath("$.clubName").value("RC Tarascon"));

        mockMvc.perform(get("/api/v1/public/site"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/admin/site/preview")
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clubName").value("RC Tarascon"))
                .andExpect(jsonPath("$.heroImageRef").value("/media/hero.jpg"))
                .andExpect(jsonPath("$.heroImageAlt").value("Stade de Tarascon"));

        mockMvc.perform(post("/api/v1/admin/site/publish")
                        .with(csrf())
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clubName").value("RC Tarascon"))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty());

        verify(auditTrail, times(1)).record(argThat(event ->
                "website.site.published".equals(event.action())
                        && "SITE_SETTINGS".equals(event.resourceType())
                        && actorAccountId.equals(event.actorAccountId())));

        mockMvc.perform(get("/api/v1/public/site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clubName").value("RC Tarascon"))
                .andExpect(jsonPath("$.introduction").value("Bienvenue au club"));

        mockMvc.perform(patch("/api/v1/admin/site/draft")
                        .with(csrf())
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "introduction": "Nouveau texte en brouillon"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.introduction").value("Nouveau texte en brouillon"));

        // Public representation remains unchanged until explicit publish
        mockMvc.perform(get("/api/v1/public/site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.introduction").value("Bienvenue au club"));
    }

    @Test
    void newsLifecycleSupportsDraftHidingPaginationLightweightSummaryAndUnpublish() throws Exception {
        MvcResult firstCreated = mockMvc.perform(post("/api/v1/admin/news")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Première actu",
                                  "summary": "Résumé 1",
                                  "body": "Corps complet numéro 1",
                                  "imageRef": "/media/news/1.jpg",
                                  "imageAlt": "Photo 1"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();

        String firstId = com.jayway.jsonpath.JsonPath.read(
                firstCreated.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/v1/public/news"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        mockMvc.perform(get("/api/v1/public/news/{id}", firstId))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/admin/news/{id}/publish", firstId)
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        Thread.sleep(10);

        MvcResult secondCreated = mockMvc.perform(post("/api/v1/admin/news")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Deuxième actu",
                                  "summary": "Résumé 2",
                                  "body": "Corps complet numéro 2"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String secondId = com.jayway.jsonpath.JsonPath.read(
                secondCreated.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/v1/admin/news/{id}/publish", secondId)
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk());

        // Public list is sorted newest first, paginated, and omits body
        mockMvc.perform(get("/api/v1/public/news")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].id").value(secondId))
                .andExpect(jsonPath("$.items[0].body").doesNotExist());

        // Public detail returns full body
        mockMvc.perform(get("/api/v1/public/news/{id}", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.body").value("Corps complet numéro 1"));

        // Unpublish hides from public
        mockMvc.perform(post("/api/v1/admin/news/{id}/unpublish", firstId)
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPUBLISHED"));

        mockMvc.perform(get("/api/v1/public/news/{id}", firstId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/public/news"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(secondId));
    }

    @Test
    void partnersOrderFilterAndVisibilityBehaveCorrectlyAcrossPublicAndAdminEndpoints() throws Exception {
        mockMvc.perform(post("/api/v1/admin/partners")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sponsor B",
                                  "kind": "SPONSOR",
                                  "displayOrder": 20,
                                  "visible": true,
                                  "websiteUrl": "https://sponsor-b.example"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/admin/partners")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Label École 3 étoiles",
                                  "kind": "SCHOOL_LABEL",
                                  "displayOrder": 5,
                                  "visible": true
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/admin/partners")
                        .with(csrf())
                        .with(user("dir").roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sponsor Masqué",
                                  "kind": "SPONSOR",
                                  "displayOrder": 1,
                                  "visible": false
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/public/partners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Label École 3 étoiles"))
                .andExpect(jsonPath("$[1].name").value("Sponsor B"));

        mockMvc.perform(get("/api/v1/public/partners").param("kind", "SCHOOL_LABEL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Label École 3 étoiles"));

        mockMvc.perform(get("/api/v1/admin/partners")
                        .param("includeHidden", "true")
                        .with(user("dir").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("Sponsor Masqué"));
    }

    private static final class TestDirectorPrincipal implements UserDetails, AuthenticatedAccount {

        private final UUID accountId;
        private final String email;

        private TestDirectorPrincipal(UUID accountId, String email) {
            this.accountId = accountId;
            this.email = email;
        }

        @Override
        public UUID accountId() {
            return accountId;
        }

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            return List.of(new SimpleGrantedAuthority("ROLE_DIRECTOR"));
        }

        @Override
        public String getPassword() {
            return "";
        }

        @Override
        public String getUsername() {
            return email;
        }
    }
}
