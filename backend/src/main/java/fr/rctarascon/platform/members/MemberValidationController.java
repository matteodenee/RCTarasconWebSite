package fr.rctarascon.platform.members;

import fr.rctarascon.platform.shared.security.AuthenticatedAccount;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/members")
@PreAuthorize("hasAnyRole('SECRETARY','DIRECTOR')")
class MemberValidationController {
    private final MemberValidationService service;
    MemberValidationController(MemberValidationService service) { this.service=service; }
    @GetMapping("/validation-requests")
    ResponseEntity<MemberValidationService.Page> list(@AuthenticationPrincipal AuthenticatedAccount actor,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.listPending(actor.accountId(),page,size));
    }
    @GetMapping("/validation-requests/{memberId}")
    ResponseEntity<MemberValidationService.Request> inspect(@AuthenticationPrincipal AuthenticatedAccount actor,@PathVariable UUID memberId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.inspect(actor.accountId(),memberId));
    }
    @PostMapping("/{memberId}/validation")
    ResponseEntity<Void> decide(@AuthenticationPrincipal AuthenticatedAccount actor,@PathVariable UUID memberId,@RequestBody Decision request) {
        service.decide(actor.accountId(),memberId,request.decision());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    record Decision(String decision) {}
}
