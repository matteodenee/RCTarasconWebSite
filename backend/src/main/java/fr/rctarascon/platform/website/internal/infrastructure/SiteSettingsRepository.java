package fr.rctarascon.platform.website.internal.infrastructure;

import fr.rctarascon.platform.website.internal.domain.SiteSettingsEntity;
import fr.rctarascon.platform.website.internal.domain.SiteSettingsState;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteSettingsRepository extends JpaRepository<SiteSettingsEntity, UUID> {

    Optional<SiteSettingsEntity> findByState(SiteSettingsState state);
}
