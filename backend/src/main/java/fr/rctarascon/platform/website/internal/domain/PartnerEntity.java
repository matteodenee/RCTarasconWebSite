package fr.rctarascon.platform.website.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "partner")
public class PartnerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "logo_ref", length = 500)
    private String logoRef;

    @Column(name = "logo_alt", length = 200)
    private String logoAlt;

    @Column(name = "website_url", length = 500)
    private String websiteUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 30)
    private PartnerKind kind;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "visible", nullable = false)
    private boolean visible;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PartnerEntity() {
    }

    public PartnerEntity(
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            PartnerKind kind,
            int displayOrder,
            boolean visible,
            Instant now) {
        this.name = name;
        this.logoRef = logoRef;
        this.logoAlt = logoAlt;
        this.websiteUrl = websiteUrl;
        this.kind = kind;
        this.displayOrder = displayOrder;
        this.visible = visible;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLogoRef() {
        return logoRef;
    }

    public String getLogoAlt() {
        return logoAlt;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public PartnerKind getKind() {
        return kind;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public boolean isVisible() {
        return visible;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateDetails(
            String name,
            String logoRef,
            String logoAlt,
            String websiteUrl,
            PartnerKind kind,
            int displayOrder,
            boolean visible,
            Instant now) {
        this.name = name;
        this.logoRef = logoRef;
        this.logoAlt = logoAlt;
        this.websiteUrl = websiteUrl;
        this.kind = kind;
        this.displayOrder = displayOrder;
        this.visible = visible;
        this.updatedAt = now;
    }
}
