package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.SeasonView;
import fr.rctarascon.platform.organization.internal.domain.BirthYearRange;
import fr.rctarascon.platform.organization.internal.domain.SeasonEntity;
import fr.rctarascon.platform.organization.internal.domain.SeasonTeamEntity;
import fr.rctarascon.platform.organization.internal.domain.TextNormalizer;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import fr.rctarascon.platform.shared.web.BusinessConflictException;
import fr.rctarascon.platform.shared.web.InvalidRequestException;
import fr.rctarascon.platform.shared.web.ResourceNotFoundException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeasonService {

    private static final int MAX_SEASON_NAME_LENGTH = 20;

    private final SeasonRepository seasonRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final OrganizationAuditSupport auditSupport;

    public SeasonService(
            SeasonRepository seasonRepository,
            SeasonTeamRepository seasonTeamRepository,
            OrganizationAuditSupport auditSupport) {
        this.seasonRepository = seasonRepository;
        this.seasonTeamRepository = seasonTeamRepository;
        this.auditSupport = auditSupport;
    }

    @Transactional(readOnly = true)
    public SeasonView getCurrentActiveSeason() {
        SeasonEntity active = seasonRepository.findByStatus(SeasonStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active season is configured."));
        return OrganizationMapper.toView(active);
    }

    @Transactional(readOnly = true)
    public List<SeasonView> listSeasons() {
        return seasonRepository.findAllByOrderByStartDateDescNameDesc()
                .stream()
                .map(OrganizationMapper::toView)
                .toList();
    }

    @Transactional
    public SeasonView createSeason(
            String rawName,
            LocalDate startDate,
            LocalDate endDate,
            UUID copyTeamsFromSeasonId,
            Integer birthYearOffset) {
        String name = TextNormalizer.normalizeRequiredName(rawName, "name", MAX_SEASON_NAME_LENGTH);
        validateDates(startDate, endDate);
        int offset = birthYearOffset != null ? birthYearOffset : 0;
        BirthYearRange.validateOffset(offset);

        if (seasonRepository.existsByName(name)) {
            throw new BusinessConflictException("A season named '" + name + "' already exists.");
        }

        List<SeasonTeamEntity> sourceTeams = List.of();
        if (copyTeamsFromSeasonId != null) {
            if (!seasonRepository.existsById(copyTeamsFromSeasonId)) {
                throw new ResourceNotFoundException("Source season not found.");
            }
            sourceTeams = seasonTeamRepository.findAllBySeasonIdWithDetails(copyTeamsFromSeasonId, false);
        }

        Instant now = Instant.now();
        SeasonEntity savedSeason = saveSeasonOrConflict(
                new SeasonEntity(name, startDate, endDate, SeasonStatus.PREPARATION, now),
                "A season named '" + name + "' already exists.");

        for (SeasonTeamEntity source : sourceTeams) {
            Short shiftedMin = BirthYearRange.shift(source.getBirthYearMin(), offset);
            Short shiftedMax = BirthYearRange.shift(source.getBirthYearMax(), offset);
            seasonTeamRepository.save(new SeasonTeamEntity(
                    savedSeason,
                    source.getTeam(),
                    shiftedMin,
                    shiftedMax,
                    true,
                    now));
        }

        return OrganizationMapper.toView(savedSeason);
    }

    @Transactional
    public SeasonView updateSeason(
            UUID seasonId,
            String rawName,
            LocalDate startDate,
            LocalDate endDate,
            SeasonStatus requestedStatus) {
        SeasonEntity season = seasonRepository.findById(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found."));

        if (season.getStatus() == SeasonStatus.ARCHIVED) {
            throw new BusinessConflictException("Archived seasons cannot be modified.");
        }

        SeasonStatus nextStatus = resolvePatchStatus(season.getStatus(), requestedStatus);
        String nextName = season.getName();
        if (rawName != null) {
            nextName = TextNormalizer.normalizeRequiredName(rawName, "name", MAX_SEASON_NAME_LENGTH);
            if (seasonRepository.existsByNameAndIdNot(nextName, seasonId)) {
                throw new BusinessConflictException("A season named '" + nextName + "' already exists.");
            }
        }

        LocalDate nextStartDate = startDate != null ? startDate : season.getStartDate();
        LocalDate nextEndDate = endDate != null ? endDate : season.getEndDate();
        validateDates(nextStartDate, nextEndDate);

        season.updateDetails(nextName, nextStartDate, nextEndDate, nextStatus, Instant.now());
        SeasonEntity saved = saveSeasonOrConflict(
                season, "A season named '" + nextName + "' already exists.");
        return OrganizationMapper.toView(saved);
    }

    @Transactional
    public SeasonView activateSeason(UUID seasonId, boolean confirmReplaceActive) {
        SeasonEntity target = seasonRepository.findById(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found."));

        if (target.getStatus() == SeasonStatus.ACTIVE) {
            throw new BusinessConflictException("Season is already active.");
        }
        if (target.getStatus() == SeasonStatus.ARCHIVED) {
            throw new BusinessConflictException("Archived seasons cannot be activated.");
        }

        Instant now = Instant.now();
        Optional<SeasonEntity> previousActive = seasonRepository.findByStatus(SeasonStatus.ACTIVE);
        if (previousActive.isPresent()) {
            if (!confirmReplaceActive) {
                throw new BusinessConflictException(
                        "An active season already exists ('"
                                + previousActive.get().getName()
                                + "'). Explicit confirmation (confirmReplaceActive: true) is required.");
            }
            SeasonEntity previous = previousActive.get();
            previous.archive(now);
            // Flush archival before activating target so uq_season_single_active is satisfied.
            seasonRepository.saveAndFlush(previous);

            target.activate(now);
            SeasonEntity activated = saveSeasonOrConflict(
                    target, "Another season was activated concurrently.");

            auditSupport.record(
                    "SEASON_ARCHIVED",
                    "SEASON",
                    previous.getId(),
                    Map.of(
                            "reason", "REPLACED_BY_ACTIVATION",
                            "seasonName", previous.getName(),
                            "replacedBySeasonId", activated.getId().toString()));
            auditSupport.record(
                    "SEASON_ACTIVATED",
                    "SEASON",
                    activated.getId(),
                    Map.of(
                            "seasonName", activated.getName(),
                            "replacedSeasonId", previous.getId().toString()));
            return OrganizationMapper.toView(activated);
        }

        target.activate(now);
        SeasonEntity activated = saveSeasonOrConflict(
                target, "Another season was activated concurrently.");
        auditSupport.record(
                "SEASON_ACTIVATED",
                "SEASON",
                activated.getId(),
                Map.of("seasonName", activated.getName()));
        return OrganizationMapper.toView(activated);
    }

    @Transactional
    public SeasonView archiveSeason(UUID seasonId) {
        SeasonEntity season = seasonRepository.findById(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found."));

        if (season.getStatus() == SeasonStatus.ARCHIVED) {
            throw new BusinessConflictException("Season is already archived.");
        }

        season.archive(Instant.now());
        SeasonEntity archived = seasonRepository.saveAndFlush(season);
        auditSupport.record(
                "SEASON_ARCHIVED",
                "SEASON",
                archived.getId(),
                Map.of("reason", "MANUAL_ARCHIVE", "seasonName", archived.getName()));
        return OrganizationMapper.toView(archived);
    }

    private static void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || !startDate.isBefore(endDate)) {
            throw new InvalidRequestException("startDate must be strictly before endDate.");
        }
    }

    private static SeasonStatus resolvePatchStatus(SeasonStatus current, SeasonStatus requested) {
        if (requested == null) {
            return current;
        }
        if (requested == SeasonStatus.ACTIVE || requested == SeasonStatus.ARCHIVED) {
            throw new BusinessConflictException(
                    "Season status cannot be set to ACTIVE or ARCHIVED via PATCH; use /activate or /archive.");
        }
        if (current == SeasonStatus.ACTIVE) {
            throw new BusinessConflictException(
                    "Active season status cannot be reverted via PATCH; use /archive.");
        }
        return requested;
    }

    private SeasonEntity saveSeasonOrConflict(SeasonEntity entity, String conflictMessage) {
        try {
            return seasonRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessConflictException(conflictMessage);
        }
    }
}
