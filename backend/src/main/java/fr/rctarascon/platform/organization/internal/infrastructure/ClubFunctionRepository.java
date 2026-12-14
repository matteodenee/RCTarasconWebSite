package fr.rctarascon.platform.organization.internal.infrastructure;

import fr.rctarascon.platform.organization.internal.domain.ClubFunctionEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClubFunctionRepository extends JpaRepository<ClubFunctionEntity, UUID> {

    @Query("""
            SELECT cf
            FROM ClubFunctionEntity cf
            WHERE (:includeInactive = true OR cf.active = true)
            ORDER BY LOWER(cf.name), cf.name
            """)
    List<ClubFunctionEntity> findAllOrdered(@Param("includeInactive") boolean includeInactive);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
