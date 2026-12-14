package fr.rctarascon.platform.organization.internal.web;

import fr.rctarascon.platform.organization.internal.application.ClubFunctionService;
import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.ClubFunctionView;
import fr.rctarascon.platform.organization.internal.web.ClubFunctionDtos.ClubFunctionResponse;
import fr.rctarascon.platform.organization.internal.web.ClubFunctionDtos.CreateClubFunctionRequest;
import fr.rctarascon.platform.organization.internal.web.ClubFunctionDtos.UpdateClubFunctionRequest;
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
@RequestMapping("/api/v1/club-functions")
@Tag(name = "Club Functions")
public class ClubFunctionController {

    private final ClubFunctionService clubFunctionService;

    public ClubFunctionController(ClubFunctionService clubFunctionService) {
        this.clubFunctionService = clubFunctionService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'SECRETARY', 'DIRECTOR')")
    @Operation(summary = "List club functions")
    public List<ClubFunctionResponse> listClubFunctions(
            @RequestParam(defaultValue = "false") boolean includeInactive,
            Authentication authentication) {
        boolean director = OrganizationWebSecurity.isDirector(authentication);
        boolean effectiveIncludeInactive = includeInactive && director;
        return clubFunctionService.listClubFunctions(effectiveIncludeInactive)
                .stream()
                .map(view -> ClubFunctionResponse.from(view, director))
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Create a club function")
    public ResponseEntity<ClubFunctionResponse> createClubFunction(
            @Valid @RequestBody CreateClubFunctionRequest request) {
        ClubFunctionView created = clubFunctionService.createClubFunction(
                request.name(),
                request.description());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(ClubFunctionResponse.from(created, true));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('DIRECTOR')")
    @Operation(summary = "Update a club function")
    public ClubFunctionResponse updateClubFunction(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateClubFunctionRequest request) {
        ClubFunctionView updated = clubFunctionService.updateClubFunction(
                id,
                request.name(),
                request.description(),
                request.active());
        return ClubFunctionResponse.from(updated, true);
    }
}
