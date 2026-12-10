package fr.rctarascon.platform.organization.internal.infrastructure;

import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.internal.domain.SeasonEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeasonRepository extends JpaRepository<SeasonEntity, UUID> {

    Optional<SeasonEntity> findByStatus(SeasonStatus status);

    List<SeasonEntity> findAllByOrderByStartDateDescNameDesc();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);
}
