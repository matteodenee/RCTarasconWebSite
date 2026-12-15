package fr.rctarascon.platform.website.internal.infrastructure;

import fr.rctarascon.platform.website.internal.domain.NewsPostEntity;
import fr.rctarascon.platform.website.internal.domain.NewsPostStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsPostRepository extends JpaRepository<NewsPostEntity, UUID> {

    Page<NewsPostEntity> findByStatusOrderByPublishedAtDescCreatedAtDesc(
            NewsPostStatus status,
            Pageable pageable);

    Optional<NewsPostEntity> findByIdAndStatus(UUID id, NewsPostStatus status);

    Page<NewsPostEntity> findAllByOrderByUpdatedAtDescCreatedAtDesc(Pageable pageable);

    Page<NewsPostEntity> findByStatusOrderByUpdatedAtDescCreatedAtDesc(
            NewsPostStatus status,
            Pageable pageable);
}
