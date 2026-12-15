package fr.rctarascon.platform.website;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.rctarascon.platform.shared.security.CurrentAccountProvider;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.InvalidRequestException;
import fr.rctarascon.platform.website.internal.application.NewsPostService;
import fr.rctarascon.platform.website.internal.application.SiteSettingsService;
import fr.rctarascon.platform.website.internal.application.WebsiteAuditSupport;
import fr.rctarascon.platform.website.internal.domain.NewsPostEntity;
import fr.rctarascon.platform.website.internal.domain.NewsPostStatus;
import fr.rctarascon.platform.website.internal.domain.WebsiteValidation;
import fr.rctarascon.platform.website.internal.infrastructure.NewsPostRepository;
import fr.rctarascon.platform.website.internal.infrastructure.SiteSettingsRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WebsiteValidationTests {

    private SiteSettingsRepository siteSettingsRepository;
    private NewsPostRepository newsPostRepository;
    private CurrentAccountProvider currentAccountProvider;
    private WebsiteAuditSupport auditSupport;
    private SiteSettingsService siteSettingsService;
    private NewsPostService newsPostService;

    @BeforeEach
    void setUp() {
        siteSettingsRepository = mock(SiteSettingsRepository.class);
        newsPostRepository = mock(NewsPostRepository.class);
        currentAccountProvider = mock(CurrentAccountProvider.class);
        auditSupport = mock(WebsiteAuditSupport.class);
        when(currentAccountProvider.currentAccountId()).thenReturn(Optional.of(UUID.randomUUID()));
        siteSettingsService = new SiteSettingsService(siteSettingsRepository, currentAccountProvider, auditSupport);
        newsPostService = new NewsPostService(newsPostRepository, currentAccountProvider, auditSupport);
    }

    @Test
    void normalizationTrimsAndConvertsEmptyOptionalFieldsToNull() {
        assertThat(WebsiteValidation.normalizeRequired("  RC Tarascon  ", "clubName", 150))
                .isEqualTo("RC Tarascon");
        assertThat(WebsiteValidation.normalizeOptional("   ", "summary", 400)).isNull();
        assertThat(WebsiteValidation.normalizeOptional(null, "summary", 400)).isNull();
        assertThat(WebsiteValidation.normalizeOptional("  Résumé  ", "summary", 400)).isEqualTo("Résumé");

        assertThatThrownBy(() -> WebsiteValidation.normalizeRequired("   ", "clubName", 150))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.normalizeRequired("a".repeat(151), "clubName", 150))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void websiteUrlValidationAllowsHttpsAndRejectsUnsafeSchemes() {
        assertThat(WebsiteValidation.validateWebsiteUrl("  https://rctarascon.fr/partenaire  "))
                .isEqualTo("https://rctarascon.fr/partenaire");
        assertThat(WebsiteValidation.validateWebsiteUrl("   ")).isNull();

        assertThatThrownBy(() -> WebsiteValidation.validateWebsiteUrl("http://rctarascon.fr"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateWebsiteUrl("javascript:alert(1)"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateWebsiteUrl("data:text/html,<script>"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateWebsiteUrl("file:///etc/passwd"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateWebsiteUrl("https:///missing-host"))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void emailValidationNormalizesValidEmailsAndRejectsMalformedOnes() {
        assertThat(WebsiteValidation.validateEmail("  contact@rctarascon.fr  ", "publicEmail"))
                .isEqualTo("contact@rctarascon.fr");
        assertThat(WebsiteValidation.validateEmail("   ", "publicEmail")).isNull();
        assertThat(WebsiteValidation.validateEmail(null, "publicEmail")).isNull();

        assertThatThrownBy(() -> WebsiteValidation.validateEmail("pas-un-email", "publicEmail"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateEmail("contact @rctarascon.fr", "publicEmail"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateEmail("contact@localhost", "publicEmail"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateEmail("contact@", "publicEmail"))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void imageRefAndRgaaAltValidationEnforcesSafePathsAndRequiredAlt() {
        assertThat(WebsiteValidation.validateImageRef(" /media/hero/stade.jpg ", "heroImageRef"))
                .isEqualTo("/media/hero/stade.jpg");
        assertThat(WebsiteValidation.validateImageRef("/media/club/logo-rct.webp", "logoRef"))
                .isEqualTo("/media/club/logo-rct.webp");
        assertThat(WebsiteValidation.validateImageRef("https://cdn.rctarascon.fr/logo.png", "logoRef"))
                .isEqualTo("https://cdn.rctarascon.fr/logo.png");
        assertThat(WebsiteValidation.validateImageRef("", "logoRef")).isNull();

        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/../secret.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/%2e%2e/api/v1/admin/site/draft", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/.%2e/secret.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/%2e./secret.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/%2E%2E/secret.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/club/%2e%2e/other.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/./logo.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media//logo.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/foo/", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/logo.png?x=1", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("/media/logo.png#frag", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("http://cdn.rctarascon.fr/a.png", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("javascript:alert(1)", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validateImageRef("data:image/png;base64,AAA", "imageRef"))
                .isInstanceOf(InvalidRequestException.class);

        WebsiteValidation.validateImageAltRule("/media/hero.jpg", "Terrain du stade", "heroImageAlt");
        WebsiteValidation.validateImageAltRule(null, null, "heroImageAlt");
        assertThatThrownBy(() -> WebsiteValidation.validateImageAltRule("/media/hero.jpg", "   ", "heroImageAlt"))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void paginationBoundsRejectNegativePageOrOutOfRangeSize() {
        WebsiteValidation.validatePagination(0, 1);
        WebsiteValidation.validatePagination(2, 50);

        assertThatThrownBy(() -> WebsiteValidation.validatePagination(-1, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validatePagination(0, 0))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebsiteValidation.validatePagination(0, 51))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void newsStatusTransitionsAndSitePublishRejectInvalidStateConflicts() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();

        NewsPostEntity draft = new NewsPostEntity(
                "Titre", null, "Contenu", null, null, NewsPostStatus.DRAFT, null, UUID.randomUUID(), now);
        when(newsPostRepository.findById(id)).thenReturn(Optional.of(draft));
        when(newsPostRepository.save(any(NewsPostEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> newsPostService.unpublishNews(id))
                .isInstanceOf(BusinessConflictException.class);

        NewsPostEntity published = newsPostService.publishNews(id);
        assertThat(published.getStatus()).isEqualTo(NewsPostStatus.PUBLISHED);
        assertThat(published.getPublishedAt()).isNotNull();
        verify(auditSupport).record(any(), any(), any(), any());

        assertThatThrownBy(() -> newsPostService.publishNews(id))
                .isInstanceOf(BusinessConflictException.class);

        NewsPostEntity unpublished = newsPostService.unpublishNews(id);
        assertThat(unpublished.getStatus()).isEqualTo(NewsPostStatus.UNPUBLISHED);

        assertThatThrownBy(() -> newsPostService.unpublishNews(id))
                .isInstanceOf(BusinessConflictException.class);

        when(siteSettingsRepository.findByState(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> siteSettingsService.publishDraft())
                .isInstanceOf(BusinessConflictException.class);
    }
}
