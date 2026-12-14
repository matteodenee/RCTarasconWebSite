package fr.rctarascon.platform.organization.internal.infrastructure;

import fr.rctarascon.platform.organization.internal.domain.SeasonTeamEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeasonTeamRepository extends JpaRepository<SeasonTeamEntity, UUID> {

    @Query("""
            SELECT st
            FROM SeasonTeamEntity st
            JOIN FETCH st.season
            JOIN FETCH st.team
            WHERE st.id = :id
            """)
    Optional<SeasonTeamEntity> findByIdWithDetails(@Param("id") UUID id);

    @Query("""
            SELECT st
            FROM SeasonTeamEntity st
            JOIN FETCH st.season
            JOIN FETCH st.team
            WHERE st.season.id = :seasonId
              AND (:includeInactive = true OR (st.active = true AND st.team.active = true))
            ORDER BY LOWER(st.team.name), st.team.name
            """)
    List<SeasonTeamEntity> findAllBySeasonIdWithDetails(
            @Param("seasonId") UUID seasonId,
            @Param("includeInactive") boolean includeInactive);

    boolean existsBySeasonIdAndTeamId(UUID seasonId, UUID teamId);
}
