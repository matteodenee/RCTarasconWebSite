package fr.rctarascon.platform.website.internal.application;

import fr.rctarascon.platform.shared.security.CurrentAccountProvider;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import fr.rctarascon.platform.website.internal.domain.SiteSettingsEntity;
import fr.rctarascon.platform.website.internal.domain.SiteSettingsState;
import fr.rctarascon.platform.website.internal.domain.WebsiteValidation;
import fr.rctarascon.platform.website.internal.infrastructure.SiteSettingsRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SiteSettingsService {

    private final SiteSettingsRepository siteSettingsRepository;
    private final CurrentAccountProvider currentAccountProvider;
    private final WebsiteAuditSupport auditSupport;

    public SiteSettingsService(
            SiteSettingsRepository siteSettingsRepository,
            CurrentAccountProvider currentAccountProvider,
            WebsiteAuditSupport auditSupport) {
        this.siteSettingsRepository = siteSettingsRepository;
        this.currentAccountProvider = currentAccountProvider;
        this.auditSupport = auditSupport;
    }

    @Transactional(readOnly = true)
    public SiteSettingsEntity getPublishedSite() {
        return siteSettingsRepository.findByState(SiteSettingsState.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("No published site settings found."));
    }

    @Transactional(readOnly = true)
    public AdminDraftView getAdminDraft() {
        Optional<SiteSettingsEntity> draftOpt = siteSettingsRepository.findByState(SiteSettingsState.DRAFT);
        Optional<SiteSettingsEntity> publishedOpt = siteSettingsRepository.findByState(SiteSettingsState.PUBLISHED);
        boolean hasDraft = draftOpt.isPresent();
        boolean hasPublished = publishedOpt.isPresent();

        SiteSettingsEntity source = draftOpt.or(() -> publishedOpt).orElse(null);
        if (source == null) {
            return new AdminDraftView(false, false, null, null, null, null, null, null, null, null, null, null);
        }
        Instant publishedAt = publishedOpt.map(SiteSettingsEntity::getPublishedAt).orElse(source.getPublishedAt());
        return new AdminDraftView(
                hasDraft,
                hasPublished,
                source.getClubName(),
                source.getPublicEmail(),
                source.getPhone(),
                source.getAddress(),
                source.getIntroduction(),
                source.getHeroImageRef(),
                source.getHeroImageAlt(),
                source.getUpdatedBy(),
                publishedAt,
                source.getUpdatedAt());
    }

    @Transactional
    public AdminDraftView upsertDraft(PatchSiteDraftCommand command) {
        Optional<SiteSettingsEntity> existingDraft = siteSettingsRepository.findByState(SiteSettingsState.DRAFT);
        Optional<SiteSettingsEntity> existingPublished = siteSettingsRepository.findByState(SiteSettingsState.PUBLISHED);

        SiteSettingsEntity base = existingDraft.or(() -> existingPublished).orElse(null);

        String clubName = command.clubName() != null
                ? WebsiteValidation.normalizeRequired(command.clubName(), "clubName", 150)
                : WebsiteValidation.normalizeRequired(base != null ? base.getClubName() : null, "clubName", 150);

        String publicEmail = command.publicEmail() != null
                ? WebsiteValidation.normalizeOptional(command.publicEmail(), "publicEmail", 255)
                : (base != null ? base.getPublicEmail() : null);

        String phone = command.phone() != null
                ? WebsiteValidation.normalizeOptional(command.phone(), "phone", 40)
                : (base != null ? base.getPhone() : null);

        String address = command.address() != null
                ? WebsiteValidation.normalizeOptional(command.address(), "address", 300)
                : (base != null ? base.getAddress() : null);

        String introduction = command.introduction() != null
                ? WebsiteValidation.normalizeOptional(command.introduction(), "introduction", Integer.MAX_VALUE)
                : (base != null ? base.getIntroduction() : null);

        String heroImageRef = command.heroImageRef() != null
                ? WebsiteValidation.validateImageRef(command.heroImageRef(), "heroImageRef")
                : (base != null ? base.getHeroImageRef() : null);

        String heroImageAlt;
        if (command.heroImageAlt() != null) {
            heroImageAlt = WebsiteValidation.normalizeOptional(command.heroImageAlt(), "heroImageAlt", 200);
        } else if (command.heroImageRef() != null && heroImageRef == null) {
            heroImageAlt = null;
        } else {
            heroImageAlt = base != null ? base.getHeroImageAlt() : null;
        }

        WebsiteValidation.validateImageAltRule(heroImageRef, heroImageAlt, "heroImageAlt");

        UUID actorAccountId = currentAccountProvider.currentAccountId().orElse(null);
        Instant now = Instant.now();

        SiteSettingsEntity draft = existingDraft.orElseGet(() -> new SiteSettingsEntity(
                SiteSettingsState.DRAFT,
                clubName,
                publicEmail,
                phone,
                address,
                introduction,
                heroImageRef,
                heroImageAlt,
                actorAccountId,
                null,
                now));
        draft.updateContent(
                clubName,
                publicEmail,
                phone,
                address,
                introduction,
                heroImageRef,
                heroImageAlt,
                actorAccountId,
                now);
        SiteSettingsEntity saved = siteSettingsRepository.save(draft);

        Instant publishedAt = existingPublished.map(SiteSettingsEntity::getPublishedAt).orElse(null);
        return new AdminDraftView(
                true,
                existingPublished.isPresent(),
                saved.getClubName(),
                saved.getPublicEmail(),
                saved.getPhone(),
                saved.getAddress(),
                saved.getIntroduction(),
                saved.getHeroImageRef(),
                saved.getHeroImageAlt(),
                saved.getUpdatedBy(),
                publishedAt,
                saved.getUpdatedAt());
    }

    @Transactional(readOnly = true)
    public SiteSettingsEntity getPreview() {
        return siteSettingsRepository.findByState(SiteSettingsState.DRAFT)
                .orElseThrow(() -> new ResourceNotFoundException("No site draft exists to preview."));
    }

    @Transactional
    public SiteSettingsEntity publishDraft() {
        SiteSettingsEntity draft = siteSettingsRepository.findByState(SiteSettingsState.DRAFT)
                .orElseThrow(() -> new BusinessConflictException("No site draft exists to publish."));

        UUID actorAccountId = currentAccountProvider.currentAccountId().orElse(null);
        Instant now = Instant.now();

        SiteSettingsEntity published = siteSettingsRepository.findByState(SiteSettingsState.PUBLISHED)
                .orElseGet(() -> new SiteSettingsEntity(
                        SiteSettingsState.PUBLISHED,
                        draft.getClubName(),
                        draft.getPublicEmail(),
                        draft.getPhone(),
                        draft.getAddress(),
                        draft.getIntroduction(),
                        draft.getHeroImageRef(),
                        draft.getHeroImageAlt(),
                        actorAccountId,
                        now,
                        now));
        published.publishFrom(draft, actorAccountId, now);
        SiteSettingsEntity saved = siteSettingsRepository.save(published);

        auditSupport.record(
                "website.site.published",
                "SITE_SETTINGS",
                saved.getId(),
                Map.of("state", SiteSettingsState.PUBLISHED.name()));

        return saved;
    }

    public record PatchSiteDraftCommand(
            String clubName,
            String publicEmail,
            String phone,
            String address,
            String introduction,
            String heroImageRef,
            String heroImageAlt) {
    }

    public record AdminDraftView(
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
    }
}
