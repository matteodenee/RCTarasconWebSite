package fr.rctarascon.platform.website.internal.web;

import fr.rctarascon.platform.website.internal.application.NewsPostService;
import fr.rctarascon.platform.website.internal.application.NewsPostService.CreateNewsCommand;
import fr.rctarascon.platform.website.internal.application.NewsPostService.PatchNewsCommand;
import fr.rctarascon.platform.website.internal.application.PartnerService;
import fr.rctarascon.platform.website.internal.application.PartnerService.CreatePartnerCommand;
import fr.rctarascon.platform.website.internal.application.PartnerService.PatchPartnerCommand;
import fr.rctarascon.platform.website.internal.application.SiteSettingsService;
import fr.rctarascon.platform.website.internal.application.SiteSettingsService.PatchSiteDraftCommand;
import fr.rctarascon.platform.website.internal.domain.NewsPostEntity;
import fr.rctarascon.platform.website.internal.domain.PartnerEntity;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.AdminNewsResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.AdminPartnerResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.AdminSiteDraftResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.CreateNewsRequest;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.CreatePartnerRequest;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PageResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PatchNewsRequest;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PatchPartnerRequest;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PatchSiteDraftRequest;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.PublicSiteResponse;
import fr.rctarascon.platform.website.internal.web.WebsiteDtos.SitePreviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('DIRECTOR')")
@Tag(name = "Website Administration")
public class AdminWebsiteController {

    private static final String ADMIN_CACHE_CONTROL = "no-store";

    private final SiteSettingsService siteSettingsService;
    private final NewsPostService newsPostService;
    private final PartnerService partnerService;

    public AdminWebsiteController(
            SiteSettingsService siteSettingsService,
            NewsPostService newsPostService,
            PartnerService partnerService) {
        this.siteSettingsService = siteSettingsService;
        this.newsPostService = newsPostService;
        this.partnerService = partnerService;
    }

    @GetMapping("/site/draft")
    @Operation(summary = "Get current site draft (or published fallback/empty state)")
    public ResponseEntity<AdminSiteDraftResponse> getSiteDraft() {
        return okNoStore(AdminSiteDraftResponse.from(siteSettingsService.getAdminDraft()));
    }

    @PatchMapping("/site/draft")
    @Operation(summary = "Create or update site draft settings")
    public ResponseEntity<AdminSiteDraftResponse> updateSiteDraft(@RequestBody PatchSiteDraftRequest request) {
        var command = new PatchSiteDraftCommand(
                request.clubName(),
                request.publicEmail(),
                request.phone(),
                request.address(),
                request.introduction(),
                request.heroImageRef(),
                request.heroImageAlt());
        return okNoStore(AdminSiteDraftResponse.from(siteSettingsService.upsertDraft(command)));
    }

    @GetMapping("/site/preview")
    @Operation(summary = "Preview site draft before publication")
    public ResponseEntity<SitePreviewResponse> previewSiteDraft() {
        return okNoStore(SitePreviewResponse.from(siteSettingsService.getPreview()));
    }

    @PostMapping("/site/publish")
    @Operation(summary = "Publish site draft atomically")
    public ResponseEntity<PublicSiteResponse> publishSiteDraft() {
        return okNoStore(PublicSiteResponse.from(siteSettingsService.publishDraft()));
    }

    @GetMapping("/news")
    @Operation(summary = "List all news posts for administration")
    public ResponseEntity<PageResponse<AdminNewsResponse>> listAdminNews(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<AdminNewsResponse> response = PageResponse.from(
                newsPostService.listAdminNews(status, page, size),
                AdminNewsResponse::from);
        return okNoStore(response);
    }

    @GetMapping("/news/{id}")
    @Operation(summary = "Get news post detail for administration")
    public ResponseEntity<AdminNewsResponse> getAdminNews(@PathVariable UUID id) {
        return okNoStore(AdminNewsResponse.from(newsPostService.getAdminNews(id)));
    }

    @PostMapping("/news")
    @Operation(summary = "Create a news post in DRAFT status")
    public ResponseEntity<AdminNewsResponse> createNews(@RequestBody CreateNewsRequest request) {
        NewsPostEntity created = newsPostService.createNews(new CreateNewsCommand(
                request.title(),
                request.summary(),
                request.body(),
                request.imageRef(),
                request.imageAlt()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location)
                .header(HttpHeaders.CACHE_CONTROL, ADMIN_CACHE_CONTROL)
                .body(AdminNewsResponse.from(created));
    }

    @PatchMapping("/news/{id}")
    @Operation(summary = "Update editorial fields of a news post")
    public ResponseEntity<AdminNewsResponse> updateNews(
            @PathVariable UUID id,
            @RequestBody PatchNewsRequest request) {
        NewsPostEntity updated = newsPostService.updateNews(id, new PatchNewsCommand(
                request.title(),
                request.summary(),
                request.body(),
                request.imageRef(),
                request.imageAlt()));
        return okNoStore(AdminNewsResponse.from(updated));
    }

    @PostMapping("/news/{id}/publish")
    @Operation(summary = "Publish a draft or unpublished news post")
    public ResponseEntity<AdminNewsResponse> publishNews(@PathVariable UUID id) {
        return okNoStore(AdminNewsResponse.from(newsPostService.publishNews(id)));
    }

    @PostMapping("/news/{id}/unpublish")
    @Operation(summary = "Unpublish a published news post")
    public ResponseEntity<AdminNewsResponse> unpublishNews(@PathVariable UUID id) {
        return okNoStore(AdminNewsResponse.from(newsPostService.unpublishNews(id)));
    }

    @GetMapping("/partners")
    @Operation(summary = "List sponsors and school labels for administration")
    public ResponseEntity<List<AdminPartnerResponse>> listAdminPartners(
            @RequestParam(defaultValue = "true") boolean includeHidden) {
        List<AdminPartnerResponse> response = partnerService.listAdminPartners(includeHidden)
                .stream()
                .map(AdminPartnerResponse::from)
                .toList();
        return okNoStore(response);
    }

    @PostMapping("/partners")
    @Operation(summary = "Create a sponsor or rugby school label")
    public ResponseEntity<AdminPartnerResponse> createPartner(@RequestBody CreatePartnerRequest request) {
        PartnerEntity created = partnerService.createPartner(new CreatePartnerCommand(
                request.name(),
                request.logoRef(),
                request.logoAlt(),
                request.websiteUrl(),
                request.kind(),
                request.displayOrder(),
                request.visible()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location)
                .header(HttpHeaders.CACHE_CONTROL, ADMIN_CACHE_CONTROL)
                .body(AdminPartnerResponse.from(created));
    }

    @PatchMapping("/partners/{id}")
    @Operation(summary = "Update a sponsor or rugby school label")
    public ResponseEntity<AdminPartnerResponse> updatePartner(
            @PathVariable UUID id,
            @RequestBody PatchPartnerRequest request) {
        PartnerEntity updated = partnerService.updatePartner(id, new PatchPartnerCommand(
                request.name(),
                request.logoRef(),
                request.logoAlt(),
                request.websiteUrl(),
                request.kind(),
                request.displayOrder(),
                request.visible()));
        return okNoStore(AdminPartnerResponse.from(updated));
    }

    private static <T> ResponseEntity<T> okNoStore(T body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, ADMIN_CACHE_CONTROL)
                .body(body);
    }
}
