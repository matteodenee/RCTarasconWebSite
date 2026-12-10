package fr.rctarascon.platform.organization.internal.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.ClubFunctionView;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

final class ClubFunctionDtos {

    private ClubFunctionDtos() {
    }

    record CreateClubFunctionRequest(
            @NotBlank @Size(max = 100) String name,
            String description) {
    }

    record UpdateClubFunctionRequest(
            @Size(max = 100) String name,
            String description,
            Boolean active) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record ClubFunctionResponse(
            UUID id,
            String name,
            String description,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {

        static ClubFunctionResponse from(ClubFunctionView view, boolean includeAuditTimestamps) {
            return new ClubFunctionResponse(
                    view.id(),
                    view.name(),
                    view.description(),
                    view.active(),
                    includeAuditTimestamps ? view.createdAt() : null,
                    includeAuditTimestamps ? view.updatedAt() : null);
        }
    }
}
