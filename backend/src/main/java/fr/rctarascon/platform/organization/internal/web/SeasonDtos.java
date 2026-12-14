package fr.rctarascon.platform.organization.internal.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.SeasonView;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

final class SeasonDtos {

    private SeasonDtos() {
    }

    record CreateSeasonRequest(
            @NotBlank @Size(max = 20) String name,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            UUID copyTeamsFromSeasonId,
            @Min(-10) @Max(10) Integer birthYearOffset) {
    }

    record UpdateSeasonRequest(
            @Size(max = 20) String name,
            LocalDate startDate,
            LocalDate endDate,
            SeasonStatus status) {
    }

    record ActivateSeasonRequest(Boolean confirmReplaceActive) {
    }

    record PublicSeasonResponse(
            UUID id,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            SeasonStatus status) {

        static PublicSeasonResponse from(SeasonView view) {
            return new PublicSeasonResponse(
                    view.id(),
                    view.name(),
                    view.startDate(),
                    view.endDate(),
                    view.status());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record SeasonResponse(
            UUID id,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            SeasonStatus status,
            Instant createdAt,
            Instant updatedAt) {

        static SeasonResponse from(SeasonView view, boolean includeAuditTimestamps) {
            return new SeasonResponse(
                    view.id(),
                    view.name(),
                    view.startDate(),
                    view.endDate(),
                    view.status(),
                    includeAuditTimestamps ? view.createdAt() : null,
                    includeAuditTimestamps ? view.updatedAt() : null);
        }
    }
}
