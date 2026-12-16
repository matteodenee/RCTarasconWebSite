package fr.rctarascon.platform.website.internal.infrastructure;

import fr.rctarascon.platform.website.internal.domain.PartnerEntity;
import fr.rctarascon.platform.website.internal.domain.PartnerKind;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerRepository extends JpaRepository<PartnerEntity, UUID> {

    List<PartnerEntity> findByVisibleTrueOrderByDisplayOrderAscNameAsc();

    List<PartnerEntity> findByVisibleTrueAndKindOrderByDisplayOrderAscNameAsc(PartnerKind kind);

    List<PartnerEntity> findAllByOrderByDisplayOrderAscNameAsc();
}
