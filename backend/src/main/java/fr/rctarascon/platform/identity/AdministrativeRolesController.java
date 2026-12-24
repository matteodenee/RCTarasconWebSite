package fr.rctarascon.platform.identity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/accounts")
@PreAuthorize("hasRole('DIRECTOR')")
class AdministrativeRolesController {
    private final AdministrativeRolesService service;

    AdministrativeRolesController(AdministrativeRolesService service) { this.service = service; }

    @GetMapping("/{accountId}")
    ResponseEntity<AdministrativeRolesService.AccountAccess> inspect(
            @AuthenticationPrincipal AccountPrincipal actor, @PathVariable UUID accountId) {
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
                .body(service.inspect(actor.accountId(), accountId));
    }

    @PutMapping("/{accountId}/roles")
    ResponseEntity<Void> roles(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable UUID accountId,
            @Valid @RequestBody RoleChange request) {
        service.replace(actor.accountId(), accountId, request.roles(), request.password());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{accountId}/disable")
    ResponseEntity<Void> disable(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable UUID accountId,
            @Valid @RequestBody Confirmation request) {
        service.disable(actor.accountId(), accountId, request.password());
        return ResponseEntity.noContent().build();
    }

    record RoleChange(@NotNull @Size(max=2) Set<@NotBlank String> roles,
                      @NotBlank @Size(max=128) String password) {}
    record Confirmation(@NotBlank @Size(max=128) String password) {}
}
