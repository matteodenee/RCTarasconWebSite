package fr.rctarascon.platform.organization.internal.web;

import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.SeasonView;
import fr.rctarascon.platform.organization.internal.application.SeasonService;
import fr.rctarascon.platform.organization.internal.web.SeasonDtos.ActivateSeasonRequest;
import fr.rctarascon.platform.organization.internal.web.SeasonDtos.CreateSeasonRequest;
import fr.rctarascon.platform.organization.internal.web.SeasonDtos.PublicSeasonResponse;
import fr.rctarascon.platform.organization.internal.web.SeasonDtos.SeasonResponse;
import fr.rctarascon.platform.organization.internal.web.SeasonDtos.UpdateSeasonRequest;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/seasons")
@Tag(name = "Seasons")
public class SeasonController {

    private final SeasonService seasonService;

    public SeasonController(SeasonService seasonService) {
        this.seasonService = seasonService;
    }

    @GetMapping("/current")
    @Operation(summary = "Get the configured active season")
    public PublicSeasonResponse getCurrentSeason() {
        return PublicSeasonResponse.from(seasonService.getCurrentActiveSeason());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'SECRETARY', 'DIRECTOR')")
    @Operation(summary = "List all seasons ordered by start date descending")
    public List<SeasonResponse> listSeasons(Authentication authentication) {
        boolean includeAuditTimestamps = OrganizationWebSecurity.isSecretaryOrDirector(authentication);
        return seasonService.listSeasons()
                .stream()
                .map(view -> SeasonResponse.from(view, includeAuditTimestamps))
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Create a new season in PREPARATION status")
    public ResponseEntity<SeasonResponse> createSeason(@Valid @RequestBody CreateSeasonRequest request) {
        SeasonView created = seasonService.createSeason(
                request.name(),
                request.startDate(),
                request.endDate(),
                request.copyTeamsFromSeasonId(),
                request.birthYearOffset());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(SeasonResponse.from(created, true));
    }

    @PatchMapping("/{seasonId}")
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Update season details or transition between PREPARATION and INTERSEASON")
    public SeasonResponse updateSeason(
            @PathVariable UUID seasonId,
            @Valid @RequestBody UpdateSeasonRequest request) {
        SeasonView updated = seasonService.updateSeason(
                seasonId,
                request.name(),
                request.startDate(),
                request.endDate(),
                request.status());
        return SeasonResponse.from(updated, true);
    }

    @PostMapping("/{seasonId}/activate")
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Atomically activate a season, optionally archiving the previous active season")
    public SeasonResponse activateSeason(
            @PathVariable UUID seasonId,
            @RequestBody(required = false) ActivateSeasonRequest request) {
        boolean confirmReplace = request != null && Boolean.TRUE.equals(request.confirmReplaceActive());
        SeasonView activated = seasonService.activateSeason(seasonId, confirmReplace);
        return SeasonResponse.from(activated, true);
    }

    @PostMapping("/{seasonId}/archive")
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Archive a season while preserving all historical data")
    public SeasonResponse archiveSeason(@PathVariable UUID seasonId) {
        return SeasonResponse.from(seasonService.archiveSeason(seasonId), true);
    }
}
