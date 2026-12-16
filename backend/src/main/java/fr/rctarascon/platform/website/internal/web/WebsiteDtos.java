package fr.rctarascon.platform.website.internal.web;

import fr.rctarascon.platform.website.internal.application.SiteSettingsService.AdminDraftView;
import fr.rctarascon.platform.website.internal.domain.NewsPostEntity;
import fr.rctarascon.platform.website.internal.domain.NewsPostStatus;
import fr.rctarascon.platform.website.internal.domain.PartnerEntity;
import fr.rctarascon.platform.website.internal.domain.PartnerKind;
import fr.rctarascon.platform.website.internal.domain.SiteSettingsEntity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;

public final class WebsiteDtos {

    private WebsiteDtos() {
    }

    public record PageResponse<T>(
            List<T> items,
            int page,
            int size,
            long totalElements,
            int totalPages) {

        public static <E, T> PageResponse<T> from(Page<E> springPage, java.util.function.Function<E, T> mapper) {
            return new PageResponse<>(
                    springPage.getContent().stream().map(mapper).toList(),
                    springPage.getNumber(),
                    springPage.getSize(),
                    springPage.getTotalElements(),
                    springPage.getTotalPages());
        }
    }

    public record PublicSiteResponse(
            String clubName,
            String publicEmail,
            String phone,
            String address,
            String introduction,
            String heroImageRef,
            String heroImageAlt,
            Instant publishedAt,
            Instant updatedAt) {

        public static PublicSiteResponse from(SiteSettingsEntity entity) {
            return new PublicSiteResponse(
                    entity.getClubName(),
                    entity.getPublicEmail(),
                    entity.getPhone(),
                    entity.getAddress(),
                    entity.getIntroduction(),
                    entity.getHeroImageRef(),
                    entity.getHeroImageAlt(),
                    entity.getPublishedAt(),
                    entity.getUpdatedAt());
        }
    }

    public record AdminSiteDraftResponse(
            boolean hasDraft,
            boolean hasPublished,
            String clubName,
            String publicEmail,
            String phone,
            String address,
            String introduction,
            String heroImageRef,
            String heroImageAlt,
            UUID updatedBy,
            Instant publishedAt,
            Instant updatedAt) {

        public static AdminSiteDraftResponse from(AdminDraftView view) {
            return new AdminSiteDraftResponse(
                    view.hasDraft(),
                    view.hasPublished(),
                    view.clubName(),
                    view.publicEmail(),
                    view.phone(),
                    view.address(),
                    view.introduction(),
                    view.heroImageRef(),
                    view.heroImageAlt(),
                    view.updatedBy(),
                    view.publishedAt(),
                    view.updatedAt());
        }
    }

    public record SitePreviewResponse(
            String clubName,
            String publicEmail,
            String phone,
            String address,
            String introduction,
            String heroImageRef,
            String heroImageAlt,
            Instant updatedAt) {

        public static SitePreviewResponse from(SiteSettingsEntity entity) {
            return new SitePreviewResponse(
                    entity.getClubName(),
                    entity.getPublicEmail(),
                    entity.getPhone(),
                    entity.getAddress(),
                    entity.getIntroduction(),
                    entity.getHeroImageRef(),
                    entity.getHeroImageAlt(),
                    entity.getUpdatedAt());
        }
    }

    public record PatchSiteDraftRequest(
            String clubName,
            String publicEmail,
            String phone,
            String address,
            String introduction,
            String heroImageRef,
            String heroImageAlt) {
    }

    public record PublicNewsSummaryResponse(
            UUID id,
            String title,
            String summary,
            String imageRef,
            String imageAlt,
            Instant publishedAt) {

        public static PublicNewsSummaryResponse from(NewsPostEntity entity) {
            return new PublicNewsSummaryResponse(
                    entity.getId(),
                    entity.getTitle(),
                    entity.getSummary(),
                    entity.getImageRef(),
                    entity.getImageAlt(),
                    entity.getPublishedAt());
        }
    }

    public record PublicNewsDetailResponse(
            UUID id,
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt,
            Instant publishedAt,
            Instant updatedAt) {

        public static PublicNewsDetailResponse from(NewsPostEntity entity) {
            return new PublicNewsDetailResponse(
                    entity.getId(),
                    entity.getTitle(),
                    entity.getSummary(),
                    entity.getBody(),
                    entity.getImageRef(),
                    entity.getImageAlt(),
                    entity.getPublishedAt(),
                    entity.getUpdatedAt());
        }
    }

    public record AdminNewsResponse(
            UUID id,
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt,
            NewsPostStatus status,
            Instant publishedAt,
            UUID createdBy,
            Instant createdAt,
            Instant updatedAt) {

        public static AdminNewsResponse from(NewsPostEntity entity) {
            return new AdminNewsResponse(
                    entity.getId(),
                    entity.getTitle(),
                    entity.getSummary(),
                    entity.getBody(),
                    entity.getImageRef(),
                    entity.getImageAlt(),
                    entity.getStatus(),
                    entity.getPublishedAt(),
                    entity.getCreatedBy(),
                    entity.getCreatedAt(),
                    entity.getUpdatedAt());
        }
    }

    public record CreateNewsRequest(
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt) {
    }

    public record PatchNewsRequest(
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt) {
    }

    public record PublicPartnerResponse(
            UUID id,
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            PartnerKind kind,
            int displayOrder) {

        public static PublicPartnerResponse from(PartnerEntity entity) {
            return new PublicPartnerResponse(
                    entity.getId(),
                    entity.getName(),
                    entity.getLogoRef(),
                    entity.getLogoAlt(),
                    entity.getWebsiteUrl(),
                    entity.getKind(),
                    entity.getDisplayOrder());
        }
    }

    public record AdminPartnerResponse(
            UUID id,
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            PartnerKind kind,
            int displayOrder,
            boolean visible,
            Instant createdAt,
            Instant updatedAt) {

        public static AdminPartnerResponse from(PartnerEntity entity) {
            return new AdminPartnerResponse(
                    entity.getId(),
                    entity.getName(),
                    entity.getLogoRef(),
                    entity.getLogoAlt(),
                    entity.getWebsiteUrl(),
                    entity.getKind(),
                    entity.getDisplayOrder(),
                    entity.isVisible(),
                    entity.getCreatedAt(),
                    entity.getUpdatedAt());
        }
    }

    public record CreatePartnerRequest(
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            String kind,
            Integer displayOrder,
            Boolean visible) {
    }

    public record PatchPartnerRequest(
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            String kind,
            Integer displayOrder,
            Boolean visible) {
    }
}
