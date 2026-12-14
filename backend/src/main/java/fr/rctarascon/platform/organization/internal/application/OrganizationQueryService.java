package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.organization.api.ClubFunctionSummary;
import fr.rctarascon.platform.organization.api.OrganizationQueryApi;
import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.api.SeasonSummary;
import fr.rctarascon.platform.organization.api.SeasonTeamSummary;
import fr.rctarascon.platform.organization.internal.domain.BirthYearRange;
import fr.rctarascon.platform.organization.internal.infrastructure.ClubFunctionRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonRepository;
import fr.rctarascon.platform.organization.internal.infrastructure.SeasonTeamRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrganizationQueryService implements OrganizationQueryApi {

    private final SeasonRepository seasonRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final ClubFunctionRepository clubFunctionRepository;

    public OrganizationQueryService(
            SeasonRepository seasonRepository,
            SeasonTeamRepository seasonTeamRepository,
            ClubFunctionRepository clubFunctionRepository) {
        this.seasonRepository = seasonRepository;
        this.seasonTeamRepository = seasonTeamRepository;
        this.clubFunctionRepository = clubFunctionRepository;
    }

    @Override
    public Optional<SeasonSummary> findActiveSeason() {
        return seasonRepository.findByStatus(SeasonStatus.ACTIVE)
                .map(OrganizationMapper::toSummary);
    }

    @Override
    public Optional<SeasonSummary> findSeasonById(UUID seasonId) {
        return seasonRepository.findById(seasonId)
                .map(OrganizationMapper::toSummary);
    }

    @Override
    public Optional<SeasonTeamSummary> findSeasonTeamById(UUID seasonTeamId) {
        return seasonTeamRepository.findByIdWithDetails(seasonTeamId)
                .map(OrganizationMapper::toSummary);
    }

    @Override
    public List<SeasonTeamSummary> findActiveSeasonTeams(UUID seasonId) {
        return seasonTeamRepository.findAllBySeasonIdWithDetails(seasonId, false)
                .stream()
                .map(OrganizationMapper::toSummary)
                .toList();
    }

    @Override
    public List<SeasonTeamSummary> findEligibleSeasonTeams(UUID seasonId, int birthYear) {
        BirthYearRange.validateBirthYear(birthYear, "birthYear");
        return seasonTeamRepository.findAllBySeasonIdWithDetails(seasonId, false)
                .stream()
                .filter(st -> BirthYearRange.isEligible(st, birthYear))
                .map(OrganizationMapper::toSummary)
                .toList();
    }

    @Override
    public Optional<ClubFunctionSummary> findClubFunctionById(UUID functionId) {
        return clubFunctionRepository.findById(functionId)
                .map(OrganizationMapper::toSummary);
    }
}
