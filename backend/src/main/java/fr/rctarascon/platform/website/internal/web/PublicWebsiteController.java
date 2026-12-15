package fr.rctarascon.platform.website.internal.web;

import fr.rctarascon.platform.website.internal.application.NewsPostService;
import fr.rctarascon.platform.website.internal.application.PartnerService;
import fr.rctarascon.platform.website.internal.application.SiteSettingsService;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PageResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PublicNewsDetailResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PublicNewsSummaryResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PublicPartnerResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PublicSiteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public Website")
public class PublicWebsiteController {

    private static final String PUBLIC_CACHE_CONTROL = "public, max-age=60, stale-while-revalidate=300";

    private final SiteSettingsService siteSettingsService;
    private final NewsPostService newsPostService;
    private final PartnerService partnerService;

    public PublicWebsiteController(
            SiteSettingsService siteSettingsService,
            NewsPostService newsPostService,
            PartnerService partnerService) {
        this.siteSettingsService = siteSettingsService;
        this.newsPostService = newsPostService;
        this.partnerService = partnerService;
    }

    @GetMapping("/site")
    @Operation(summary = "Get published public site configuration")
    public ResponseEntity<PublicSiteResponse> getPublicSite() {
        PublicSiteResponse response = PublicSiteResponse.from(siteSettingsService.getPublishedSite());
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE_CONTROL)
                .body(response);
    }

    @GetMapping("/news")
    @Operation(summary = "List published news posts (paginated, lightweight projection)")
    public ResponseEntity<PageResponse<PublicNewsSummaryResponse>> listPublicNews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResponse<PublicNewsSummaryResponse> response = PageResponse.from(
                newsPostService.listPublicNews(page, size),
                PublicNewsSummaryResponse::from);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE_CONTROL)
                .body(response);
    }

    @GetMapping("/news/{id}")
    @Operation(summary = "Get full detail of a published news post")
    public ResponseEntity<PublicNewsDetailResponse> getPublicNews(@PathVariable UUID id) {
        PublicNewsDetailResponse response = PublicNewsDetailResponse.from(newsPostService.getPublicNews(id));
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE_CONTROL)
                .body(response);
    }

    @GetMapping("/partners")
    @Operation(summary = "List visible sponsors and rugby school labels")
    public ResponseEntity<List<PublicPartnerResponse>> listPublicPartners(
            @RequestParam(required = false) String kind) {
        List<PublicPartnerResponse> response = partnerService.listPublicPartners(kind)
                .stream()
                .map(PublicPartnerResponse::from)
                .toList();
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE_CONTROL)
                .body(response);
    }
}
