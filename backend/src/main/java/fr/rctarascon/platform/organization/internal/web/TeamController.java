package fr.rctarascon.platform.organization.internal.web;

import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.TeamView;
import fr.rctarascon.platform.organization.internal.application.SeasonTeamService;
import fr.rctarascon.platform.organization.internal.application.TeamService;
import fr.rctarascon.platform.organization.internal.web.TeamDtos.CreateTeamRequest;
import fr.rctarascon.platform.organization.internal.web.TeamDtos.SeasonTeamResponse;
import fr.rctarascon.platform.organization.internal.web.TeamDtos.TeamResponse;
import fr.rctarascon.platform.organization.internal.web.TeamDtos.UpdateTeamRequest;
import fr.rctarascon.platform.shared.web.InvalidRequestException;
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
@RequestMapping("/api/v1/teams")
@Tag(name = "Teams")
public class TeamController {

    private final TeamService teamService;
    private final SeasonTeamService seasonTeamService;

    public TeamController(TeamService teamService, SeasonTeamService seasonTeamService) {
        this.teamService = teamService;
        this.seasonTeamService = seasonTeamService;
    }

    @GetMapping
    @Operation(summary = "List permanent teams or season-scoped teams")
    public List<?> listTeams(
            @RequestParam(required = false) UUID seasonId,
            @RequestParam(required = false) Integer birthYear,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            Authentication authentication) {
        boolean staff = OrganizationWebSecurity.isSecretaryOrDirector(authentication);
        boolean effectiveIncludeInactive = includeInactive && staff;

        if (seasonId == null) {
            if (birthYear != null) {
                throw new InvalidRequestException("birthYear filter requires seasonId.");
            }
            return teamService.listTeams(effectiveIncludeInactive)
                    .stream()
                    .map(view -> TeamResponse.from(view, staff))
                    .toList();
        }

        return seasonTeamService.listSeasonTeams(seasonId, birthYear, effectiveIncludeInactive)
                .stream()
                .map(view -> SeasonTeamResponse.from(view, staff))
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Create a permanent team")
    public ResponseEntity<TeamResponse> createTeam(@Valid @RequestBody CreateTeamRequest request) {
        TeamView created = teamService.createTeam(request.name(), request.description());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(TeamResponse.from(created, true));
    }

    @PatchMapping("/{teamId}")
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Update a permanent team")
    public TeamResponse updateTeam(
            @PathVariable UUID teamId,
            @Valid @RequestBody UpdateTeamRequest request) {
        TeamView updated = teamService.updateTeam(
                teamId,
                request.name(),
                request.description(),
                request.active());
        return TeamResponse.from(updated, true);
    }
}
