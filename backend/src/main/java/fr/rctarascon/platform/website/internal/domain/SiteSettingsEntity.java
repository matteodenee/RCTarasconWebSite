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
@Table(name = "site_settings")
public class SiteSettingsEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 20, unique = true)
    private SiteSettingsState state;

    @Column(name = "club_name", nullable = false, length = 150)
    private String clubName;

    @Column(name = "public_email", length = 255)
    private String publicEmail;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "address", length = 300)
    private String address;

    @Column(name = "introduction", columnDefinition = "TEXT")
    private String introduction;

    @Column(name = "hero_image_ref", length = 500)
    private String heroImageRef;

    @Column(name = "hero_image_alt", length = 200)
    private String heroImageAlt;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SiteSettingsEntity() {
    }

    public SiteSettingsEntity(
            SiteSettingsState state,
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
        this.state = state;
        this.clubName = clubName;
        this.publicEmail = publicEmail;
        this.phone = phone;
        this.address = address;
        this.introduction = introduction;
        this.heroImageRef = heroImageRef;
        this.heroImageAlt = heroImageAlt;
        this.updatedBy = updatedBy;
        this.publishedAt = publishedAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public SiteSettingsState getState() {
        return state;
    }

    public String getClubName() {
        return clubName;
    }

    public String getPublicEmail() {
        return publicEmail;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public String getIntroduction() {
        return introduction;
    }

    public String getHeroImageRef() {
        return heroImageRef;
    }

    public String getHeroImageAlt() {
        return heroImageAlt;
    }

    public UUID getUpdatedBy() {
        return updatedBy;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateContent(
            String clubName,
            String publicEmail,
            String phone,
            String address,
            String introduction,
            String heroImageRef,
            String heroImageAlt,
            UUID updatedBy,
            Instant updatedAt) {
        this.clubName = clubName;
        this.publicEmail = publicEmail;
        this.phone = phone;
        this.address = address;
        this.introduction = introduction;
        this.heroImageRef = heroImageRef;
        this.heroImageAlt = heroImageAlt;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public void publishFrom(SiteSettingsEntity draft, UUID actorAccountId, Instant now) {
        this.clubName = draft.getClubName();
        this.publicEmail = draft.getPublicEmail();
        this.phone = draft.getPhone();
        this.address = draft.getAddress();
        this.introduction = draft.getIntroduction();
        this.heroImageRef = draft.getHeroImageRef();
        this.heroImageAlt = draft.getHeroImageAlt();
        this.updatedBy = actorAccountId;
        this.publishedAt = now;
        this.updatedAt = now;
    }
}
