package fr.rctarascon.platform.organization.internal.infrastructure;

import fr.rctarascon.platform.organization.internal.domain.TeamEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeamRepository extends JpaRepository<TeamEntity, UUID> {

    @Query("SELECT t FROM TeamEntity t WHERE (:includeInactive = true OR t.active = true) ORDER BY LOWER(t.name), t.name")
    List<TeamEntity> findAllOrdered(@Param("includeInactive") boolean includeInactive);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
