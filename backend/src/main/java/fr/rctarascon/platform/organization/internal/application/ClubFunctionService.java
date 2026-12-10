package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.ClubFunctionView;
import fr.rctarascon.platform.organization.internal.domain.ClubFunctionEntity;
import fr.rctarascon.platform.organization.internal.domain.TextNormalizer;
import fr.rctarascon.platform.organization.internal.infrastructure.ClubFunctionRepository;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClubFunctionService {

    private static final int MAX_FUNCTION_NAME_LENGTH = 100;

    private final ClubFunctionRepository clubFunctionRepository;

    public ClubFunctionService(ClubFunctionRepository clubFunctionRepository) {
        this.clubFunctionRepository = clubFunctionRepository;
    }

    @Transactional(readOnly = true)
    public List<ClubFunctionView> listClubFunctions(boolean includeInactive) {
        return clubFunctionRepository.findAllOrdered(includeInactive)
                .stream()
                .map(OrganizationMapper::toView)
                .toList();
    }

    @Transactional
    public ClubFunctionView createClubFunction(String rawName, String rawDescription) {
        String name = TextNormalizer.normalizeRequiredName(rawName, "name", MAX_FUNCTION_NAME_LENGTH);
        String description = TextNormalizer.normalizeOptionalDescription(rawDescription);

        if (clubFunctionRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessConflictException("A club function named '" + name + "' already exists.");
        }

        ClubFunctionEntity saved = saveOrConflict(
                new ClubFunctionEntity(name, description, true, Instant.now()),
                "A club function named '" + name + "' already exists.");
        return OrganizationMapper.toView(saved);
    }

    @Transactional
    public ClubFunctionView updateClubFunction(
            UUID functionId,
            String rawName,
            String rawDescription,
            Boolean active) {
        ClubFunctionEntity entity = clubFunctionRepository.findById(functionId)
                .orElseThrow(() -> new ResourceNotFoundException("Club function not found."));

        String nextName = entity.getName();
        if (rawName != null) {
            nextName = TextNormalizer.normalizeRequiredName(rawName, "name", MAX_FUNCTION_NAME_LENGTH);
            if (clubFunctionRepository.existsByNameIgnoreCaseAndIdNot(nextName, functionId)) {
                throw new BusinessConflictException("A club function named '" + nextName + "' already exists.");
            }
        }

        String nextDescription = rawDescription != null
                ? TextNormalizer.normalizeOptionalDescription(rawDescription)
                : entity.getDescription();
        boolean nextActive = active != null ? active : entity.isActive();

        entity.update(nextName, nextDescription, nextActive, Instant.now());
        ClubFunctionEntity saved = saveOrConflict(
                entity, "A club function named '" + nextName + "' already exists.");
        return OrganizationMapper.toView(saved);
    }

    private ClubFunctionEntity saveOrConflict(ClubFunctionEntity entity, String conflictMessage) {
        try {
            return clubFunctionRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessConflictException(conflictMessage);
        }
    }
}
