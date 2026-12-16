package fr.rctarascon.platform.website.internal.application;

import fr.rctarascon.platform.shared.web.InvalidRequestException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import fr.rctarascon.platform.website.internal.domain.PartnerEntity;
import fr.rctarascon.platform.website.internal.domain.PartnerKind;
import fr.rctarascon.platform.website.internal.domain.WebsiteValidation;
import fr.rctarascon.platform.website.internal.infrastructure.PartnerRepository;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PartnerService {

    private final PartnerRepository partnerRepository;
    private final WebsiteAuditSupport auditSupport;

    public PartnerService(
            PartnerRepository partnerRepository,
            WebsiteAuditSupport auditSupport) {
        this.partnerRepository = partnerRepository;
        this.auditSupport = auditSupport;
    }

    @Transactional(readOnly = true)
    public List<PartnerEntity> listPublicPartners(String kindParam) {
        if (kindParam == null || kindParam.isBlank()) {
            return partnerRepository.findByVisibleTrueOrderByDisplayOrderAscNameAsc();
        }
        PartnerKind kind = parseKind(kindParam);
        return partnerRepository.findByVisibleTrueAndKindOrderByDisplayOrderAscNameAsc(kind);
    }

    @Transactional(readOnly = true)
    public List<PartnerEntity> listAdminPartners(boolean includeHidden) {
        if (includeHidden) {
            return partnerRepository.findAllByOrderByDisplayOrderAscNameAsc();
        }
        return partnerRepository.findByVisibleTrueOrderByDisplayOrderAscNameAsc();
    }

    @Transactional
    public PartnerEntity createPartner(CreatePartnerCommand command) {
        String name = WebsiteValidation.normalizeRequired(command.name(), "name", 150);
        PartnerKind kind = parseRequiredKind(command.kind());
        int displayOrder = validateDisplayOrder(command.displayOrder() != null ? command.displayOrder() : 0);
        boolean visible = command.visible() == null || command.visible();
        String websiteUrl = WebsiteValidation.validateWebsiteUrl(command.websiteUrl());
        String logoRef = WebsiteValidation.validateImageRef(command.logoRef(), "logoRef");
        String logoAlt = WebsiteValidation.normalizeOptional(command.logoAlt(), "logoAlt", 200);
        WebsiteValidation.validateImageAltRule(logoRef, logoAlt, "logoAlt");

        PartnerEntity entity = new PartnerEntity(
                name,
                logoRef,
                logoAlt,
                websiteUrl,
                kind,
                displayOrder,
                visible,
                Instant.now());
        PartnerEntity saved = partnerRepository.save(entity);

        auditSupport.record(
                "website.partner.created",
                "PARTNER",
                saved.getId(),
                Map.of("kind", saved.getKind().name(), "visible", saved.isVisible()));

        return saved;
    }

    @Transactional
    public PartnerEntity updatePartner(UUID id, PatchPartnerCommand command) {
        PartnerEntity entity = partnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found."));

        String name = command.name() != null
                ? WebsiteValidation.normalizeRequired(command.name(), "name", 150)
                : entity.getName();

        PartnerKind kind = command.kind() != null
                ? parseRequiredKind(command.kind())
                : entity.getKind();

        int displayOrder = command.displayOrder() != null
                ? validateDisplayOrder(command.displayOrder())
                : entity.getDisplayOrder();

        boolean visible = command.visible() != null
                ? command.visible()
                : entity.isVisible();

        String websiteUrl = command.websiteUrl() != null
                ? WebsiteValidation.validateWebsiteUrl(command.websiteUrl())
                : entity.getWebsiteUrl();

        String logoRef = command.logoRef() != null
                ? WebsiteValidation.validateImageRef(command.logoRef(), "logoRef")
                : entity.getLogoRef();

        String logoAlt;
        if (command.logoAlt() != null) {
            logoAlt = WebsiteValidation.normalizeOptional(command.logoAlt(), "logoAlt", 200);
        } else if (command.logoRef() != null && logoRef == null) {
            logoAlt = null;
        } else {
            logoAlt = entity.getLogoAlt();
        }

        WebsiteValidation.validateImageAltRule(logoRef, logoAlt, "logoAlt");

        entity.updateDetails(name, logoRef, logoAlt, websiteUrl, kind, displayOrder, visible, Instant.now());
        PartnerEntity saved = partnerRepository.save(entity);

        auditSupport.record(
                "website.partner.updated",
                "PARTNER",
                saved.getId(),
                Map.of("kind", saved.getKind().name(), "visible", saved.isVisible()));

        return saved;
    }

    private static PartnerKind parseRequiredKind(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidRequestException("kind must not be blank.");
        }
        return parseKind(raw);
    }

    private static PartnerKind parseKind(String raw) {
        try {
            return PartnerKind.valueOf(raw.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("Invalid partner kind: " + raw);
        }
    }

    private static int validateDisplayOrder(int displayOrder) {
        if (displayOrder < 0) {
            throw new InvalidRequestException("displayOrder must be greater than or equal to 0.");
        }
        return displayOrder;
    }

    public record CreatePartnerCommand(
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            String kind,
            Integer displayOrder,
            Boolean visible) {
    }

    public record PatchPartnerCommand(
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            String kind,
            Integer displayOrder,
            Boolean visible) {
    }
}
