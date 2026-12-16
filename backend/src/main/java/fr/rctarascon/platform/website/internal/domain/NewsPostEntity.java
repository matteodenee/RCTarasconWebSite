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
@Table(name = "news_post")
public class NewsPostEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "summary", length = 400)
    private String summary;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "image_ref", length = 500)
    private String imageRef;

    @Column(name = "image_alt", length = 200)
    private String imageAlt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private NewsPostStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_by", updatable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected NewsPostEntity() {
    }

    public NewsPostEntity(
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt,
            NewsPostStatus status,
            Instant publishedAt,
            UUID createdBy,
            Instant now) {
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.imageRef = imageRef;
        this.imageAlt = imageAlt;
        this.status = status;
        this.publishedAt = publishedAt;
        this.createdBy = createdBy;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getBody() {
        return body;
    }

    public String getImageRef() {
        return imageRef;
    }

    public String getImageAlt() {
        return imageAlt;
    }

    public NewsPostStatus getStatus() {
        return status;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateEditorial(
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt,
            Instant now) {
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.imageRef = imageRef;
        this.imageAlt = imageAlt;
        this.updatedAt = now;
    }

    public void publish(Instant now) {
        this.status = NewsPostStatus.PUBLISHED;
        if (this.publishedAt == null) {
            this.publishedAt = now;
        }
        this.updatedAt = now;
    }

    public void unpublish(Instant now) {
        this.status = NewsPostStatus.UNPUBLISHED;
        this.updatedAt = now;
    }
}
