package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.TeamView;
import fr.rctarascon.platform.organization.internal.domain.TeamEntity;
import fr.rctarascon.platform.organization.internal.domain.TextNormalizer;
import fr.rctarascon.platform.organization.internal.infrastructure.TeamRepository;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeamService {

    private static final int MAX_TEAM_NAME_LENGTH = 150;

    private final TeamRepository teamRepository;

    public TeamService(TeamRepository teamRepository) {
        this.teamRepository = teamRepository;
    }

    @Transactional(readOnly = true)
    public List<TeamView> listTeams(boolean includeInactive) {
        return teamRepository.findAllOrdered(includeInactive)
                .stream()
                .map(OrganizationMapper::toView)
                .toList();
    }

    @Transactional
    public TeamView createTeam(String rawName, String rawDescription) {
        String name = TextNormalizer.normalizeRequiredName(rawName, "name", MAX_TEAM_NAME_LENGTH);
        String description = TextNormalizer.normalizeOptionalDescription(rawDescription);

        if (teamRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessConflictException("A team named '" + name + "' already exists.");
        }

        TeamEntity saved = saveOrConflict(
                new TeamEntity(name, description, true, Instant.now()),
                "A team named '" + name + "' already exists.");
        return OrganizationMapper.toView(saved);
    }

    @Transactional
    public TeamView updateTeam(UUID teamId, String rawName, String rawDescription, Boolean active) {
        TeamEntity team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found."));

        String nextName = team.getName();
        if (rawName != null) {
            nextName = TextNormalizer.normalizeRequiredName(rawName, "name", MAX_TEAM_NAME_LENGTH);
            if (teamRepository.existsByNameIgnoreCaseAndIdNot(nextName, teamId)) {
                throw new BusinessConflictException("A team named '" + nextName + "' already exists.");
            }
        }

        String nextDescription = rawDescription != null
                ? TextNormalizer.normalizeOptionalDescription(rawDescription)
                : team.getDescription();
        boolean nextActive = active != null ? active : team.isActive();

        team.update(nextName, nextDescription, nextActive, Instant.now());
        TeamEntity saved = saveOrConflict(
                team, "A team named '" + nextName + "' already exists.");
        return OrganizationMapper.toView(saved);
    }

    private TeamEntity saveOrConflict(TeamEntity entity, String conflictMessage) {
        try {
            return teamRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessConflictException(conflictMessage);
        }
    }
}
