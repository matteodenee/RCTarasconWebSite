package fr.rctarascon.platform.organization.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationQueryApi {

    Optional<SeasonSummary> findActiveSeason();

    Optional<SeasonSummary> findSeasonById(UUID seasonId);

    Optional<SeasonTeamSummary> findSeasonTeamById(UUID seasonTeamId);

    List<SeasonTeamSummary> findActiveSeasonTeams(UUID seasonId);

    List<SeasonTeamSummary> findEligibleSeasonTeams(UUID seasonId, int birthYear);

    Optional<ClubFunctionSummary> findClubFunctionById(UUID functionId);
}
