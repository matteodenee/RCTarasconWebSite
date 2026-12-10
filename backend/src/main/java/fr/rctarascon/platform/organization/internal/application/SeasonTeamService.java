package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.SeasonTeamView;
import fr.rctarascon.platform.organization.internal.domain.BirthYearRange;
import fr.rctarascon.platform.organization.internal.domain.SeasonEntity;
import fr.rctarascon.platform.organization.internal.domain.SeasonTeamEntity;
import fr.rctarascon.platform.organization.internal.domain.TeamEntity;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.TeamRepository;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeasonTeamService {

    private final SeasonRepository seasonRepository;
    private final TeamRepository teamRepository;
    private final SeasonTeamRepository seasonTeamRepository;

    public SeasonTeamService(
            SeasonRepository seasonRepository,
            TeamRepository teamRepository,
            SeasonTeamRepository seasonTeamRepository) {
        this.seasonRepository = seasonRepository;
        this.teamRepository = teamRepository;
        this.seasonTeamRepository = seasonTeamRepository;
    }

    @Transactional(readOnly = true)
    public List<SeasonTeamView> listSeasonTeams(UUID seasonId, Integer birthYear, boolean includeInactive) {
        if (!seasonRepository.existsById(seasonId)) {
            throw new ResourceNotFoundException("Season not found.");
        }
        if (birthYear != null) {
            BirthYearRange.validateBirthYear(birthYear, "birthYear");
        }
        return seasonTeamRepository.findAllBySeasonIdWithDetails(seasonId, includeInactive)
                .stream()
                .filter(st -> birthYear == null || matchesBirthYear(st, birthYear))
                .map(OrganizationMapper::toView)
                .toList();
    }

    @Transactional
    public SeasonTeamView addTeamToSeason(
            UUID seasonId,
            UUID teamId,
            Integer birthYearMin,
            Integer birthYearMax) {
        BirthYearRange.validateBounds(birthYearMin, birthYearMax);

        SeasonEntity season = seasonRepository.findById(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found."));
        TeamEntity team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found."));

        if (season.getStatus() == SeasonStatus.ARCHIVED) {
            throw new BusinessConflictException("Cannot associate teams to an archived season.");
        }
        if (!team.isActive()) {
            throw new BusinessConflictException("Cannot associate an inactive team to a season.");
        }
        if (seasonTeamRepository.existsBySeasonIdAndTeamId(seasonId, teamId)) {
            throw new BusinessConflictException("Team is already associated with this season.");
        }

        SeasonTeamEntity entity = new SeasonTeamEntity(
                season,
                team,
                BirthYearRange.toShort(birthYearMin),
                BirthYearRange.toShort(birthYearMax),
                true,
                Instant.now());
        try {
            return OrganizationMapper.toView(seasonTeamRepository.saveAndFlush(entity));
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessConflictException("Team is already associated with this season.");
        }
    }

    @Transactional
    public SeasonTeamView updateSeasonTeam(
            UUID seasonTeamId,
            Optional<Integer> birthYearMin,
            Optional<Integer> birthYearMax,
            Boolean active) {
        SeasonTeamEntity entity = seasonTeamRepository.findByIdWithDetails(seasonTeamId)
                .orElseThrow(() -> new ResourceNotFoundException("Season team association not found."));

        if (entity.getSeason().getStatus() == SeasonStatus.ARCHIVED) {
            throw new BusinessConflictException("Cannot modify team associations of an archived season.");
        }

        Integer nextMin = birthYearMin == null
                ? BirthYearRange.toInteger(entity.getBirthYearMin())
                : birthYearMin.orElse(null);
        Integer nextMax = birthYearMax == null
                ? BirthYearRange.toInteger(entity.getBirthYearMax())
                : birthYearMax.orElse(null);
        BirthYearRange.validateBounds(nextMin, nextMax);

        boolean nextActive = active != null ? active : entity.isActive();
        entity.update(
                BirthYearRange.toShort(nextMin),
                BirthYearRange.toShort(nextMax),
                nextActive,
                Instant.now());
        return OrganizationMapper.toView(seasonTeamRepository.saveAndFlush(entity));
    }

    private static boolean matchesBirthYear(SeasonTeamEntity st, int birthYear) {
        Short min = st.getBirthYearMin();
        Short max = st.getBirthYearMax();
        return (min == null || birthYear >= min) && (max == null || birthYear <= max);
    }
}
