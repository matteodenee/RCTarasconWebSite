package fr.rctarascon.platform.organization.internal.web;

import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.SeasonTeamView;
import fr.rctarascon.platform.organization.internal.application.SeasonTeamService;
import fr.rctarascon.platform.organization.internal.web.TeamDtos.CreateSeasonTeamRequest;
import fr.rctarascon.platform.organization.internal.web.TeamDtos.SeasonTeamResponse;
import fr.rctarascon.platform.organization.internal.web.TeamDtos.UpdateSeasonTeamRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Season Teams")
public class SeasonTeamController {

    private final SeasonTeamService seasonTeamService;

    public SeasonTeamController(SeasonTeamService seasonTeamService) {
        this.seasonTeamService = seasonTeamService;
    }

    @GetMapping("/seasons/{seasonId}/teams")
    @Operation(summary = "List teams associated with a season")
    public List<SeasonTeamResponse> listSeasonTeams(
            @PathVariable UUID seasonId,
            @RequestParam(required = false) Integer birthYear,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            Authentication authentication) {
        boolean staff = OrganizationWebSecurity.isSecretaryOrDirector(authentication);
        boolean effectiveIncludeInactive = includeInactive && staff;
        return seasonTeamService.listSeasonTeams(seasonId, birthYear, effectiveIncludeInactive)
                .stream()
                .map(view -> SeasonTeamResponse.from(view, staff))
                .toList();
    }

    @PostMapping("/seasons/{seasonId}/teams")
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Associate a permanent team with a season")
    public ResponseEntity<SeasonTeamResponse> addTeamToSeason(
            @PathVariable UUID seasonId,
            @Valid @RequestBody CreateSeasonTeamRequest request) {
        SeasonTeamView created = seasonTeamService.addTeamToSeason(
                seasonId,
                request.teamId(),
                request.birthYearMin(),
                request.birthYearMax());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/season-teams/{id}")
                .buildAndExpand(created.seasonTeamId())
                .toUri();
        return ResponseEntity.created(location).body(SeasonTeamResponse.from(created, true));
    }

    @PatchMapping("/season-teams/{id}")
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Update birth year bounds or active state for a season team association")
    public SeasonTeamResponse updateSeasonTeam(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSeasonTeamRequest request) {
        SeasonTeamView updated = seasonTeamService.updateSeasonTeam(
                id,
                request.birthYearMin(),
                request.birthYearMax(),
                request.active());
        return SeasonTeamResponse.from(updated, true);
    }
}
