package fr.rctarascon.platform.website.internal.application;

import fr.rctarascon.platform.shared.security.CurrentAccountProvider;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.InvalidRequestException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import fr.rctarascon.platform.website.internal.domain.NewsPostEntity;
import fr.rctarascon.platform.website.internal.domain.NewsPostStatus;
import fr.rctarascon.platform.website.internal.domain.WebsiteValidation;
import fr.rctarascon.platform.website.internal.infrastructure.NewsPostRepository;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewsPostService {

    private final NewsPostRepository newsPostRepository;
    private final CurrentAccountProvider currentAccountProvider;
    private final WebsiteAuditSupport auditSupport;

    public NewsPostService(
            NewsPostRepository newsPostRepository,
            CurrentAccountProvider currentAccountProvider,
            WebsiteAuditSupport auditSupport) {
        this.newsPostRepository = newsPostRepository;
        this.currentAccountProvider = currentAccountProvider;
        this.auditSupport = auditSupport;
    }

    @Transactional(readOnly = true)
    public Page<NewsPostEntity> listPublicNews(int page, int size) {
        WebsiteValidation.validatePagination(page, size);
        return newsPostRepository.findByStatusOrderByPublishedAtDescCreatedAtDesc(
                NewsPostStatus.PUBLISHED,
                PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public NewsPostEntity getPublicNews(UUID id) {
        return newsPostRepository.findByIdAndStatus(id, NewsPostStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published news post not found."));
    }

    @Transactional(readOnly = true)
    public Page<NewsPostEntity> listAdminNews(String statusParam, int page, int size) {
        WebsiteValidation.validatePagination(page, size);
        PageRequest pageRequest = PageRequest.of(page, size);
        if (statusParam == null || statusParam.isBlank()) {
            return newsPostRepository.findAllByOrderByUpdatedAtDescCreatedAtDesc(pageRequest);
        }
        NewsPostStatus status = parseStatus(statusParam);
        return newsPostRepository.findByStatusOrderByUpdatedAtDescCreatedAtDesc(status, pageRequest);
    }

    @Transactional(readOnly = true)
    public NewsPostEntity getAdminNews(UUID id) {
        return newsPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News post not found."));
    }

    @Transactional
    public NewsPostEntity createNews(CreateNewsCommand command) {
        String title = WebsiteValidation.normalizeRequired(command.title(), "title", 200);
        String summary = WebsiteValidation.normalizeOptional(command.summary(), "summary", 400);
        String body = WebsiteValidation.normalizeRequired(command.body(), "body", Integer.MAX_VALUE);
        String imageRef = WebsiteValidation.validateImageRef(command.imageRef(), "imageRef");
        String imageAlt = WebsiteValidation.normalizeOptional(command.imageAlt(), "imageAlt", 200);
        WebsiteValidation.validateImageAltRule(imageRef, imageAlt, "imageAlt");

        UUID actorAccountId = currentAccountProvider.currentAccountId().orElse(null);
        Instant now = Instant.now();

        NewsPostEntity entity = new NewsPostEntity(
                title,
                summary,
                body,
                imageRef,
                imageAlt,
                NewsPostStatus.DRAFT,
                null,
                actorAccountId,
                now);
        return newsPostRepository.save(entity);
    }

    @Transactional
    public NewsPostEntity updateNews(UUID id, PatchNewsCommand command) {
        NewsPostEntity entity = newsPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News post not found."));

        String title = command.title() != null
                ? WebsiteValidation.normalizeRequired(command.title(), "title", 200)
                : entity.getTitle();

        String summary = command.summary() != null
                ? WebsiteValidation.normalizeOptional(command.summary(), "summary", 400)
                : entity.getSummary();

        String body = command.body() != null
                ? WebsiteValidation.normalizeRequired(command.body(), "body", Integer.MAX_VALUE)
                : entity.getBody();

        String imageRef = command.imageRef() != null
                ? WebsiteValidation.validateImageRef(command.imageRef(), "imageRef")
                : entity.getImageRef();

        String imageAlt;
        if (command.imageAlt() != null) {
            imageAlt = WebsiteValidation.normalizeOptional(command.imageAlt(), "imageAlt", 200);
        } else if (command.imageRef() != null && imageRef == null) {
            imageAlt = null;
        } else {
            imageAlt = entity.getImageAlt();
        }

        WebsiteValidation.validateImageAltRule(imageRef, imageAlt, "imageAlt");

        entity.updateEditorial(title, summary, body, imageRef, imageAlt, Instant.now());
        return newsPostRepository.save(entity);
    }

    @Transactional
    public NewsPostEntity publishNews(UUID id) {
        NewsPostEntity entity = newsPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News post not found."));
        if (entity.getStatus() == NewsPostStatus.PUBLISHED) {
            throw new BusinessConflictException("News post is already published.");
        }
        entity.publish(Instant.now());
        NewsPostEntity saved = newsPostRepository.save(entity);

        auditSupport.record(
                "website.news.published",
                "NEWS_POST",
                saved.getId(),
                Map.of("status", saved.getStatus().name()));

        return saved;
    }

    @Transactional
    public NewsPostEntity unpublishNews(UUID id) {
        NewsPostEntity entity = newsPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News post not found."));
        if (entity.getStatus() != NewsPostStatus.PUBLISHED) {
            throw new BusinessConflictException("Only a published news post can be unpublished.");
        }
        entity.unpublish(Instant.now());
        NewsPostEntity saved = newsPostRepository.save(entity);

        auditSupport.record(
                "website.news.unpublished",
                "NEWS_POST",
                saved.getId(),
                Map.of("status", saved.getStatus().name()));

        return saved;
    }

    private static NewsPostStatus parseStatus(String raw) {
        try {
            return NewsPostStatus.valueOf(raw.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("Invalid news status: " + raw);
        }
    }

    public record CreateNewsCommand(
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt) {
    }

    public record PatchNewsCommand(
            String title,
            String summary,
            String body,
            String imageRef,
            String imageAlt) {
    }
}
