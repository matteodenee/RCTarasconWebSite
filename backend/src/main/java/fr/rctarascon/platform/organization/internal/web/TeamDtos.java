package fr.rctarascon.platform.organization.internal.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.SeasonTeamView;
import fr.rctarascon.platform.organization.internal.application.OrganizationMapper.TeamView;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

final class TeamDtos {

    private TeamDtos() {
    }

    record CreateTeamRequest(
            @NotBlank @Size(max = 150) String name,
            String description) {
    }

    record UpdateTeamRequest(
            @Size(max = 150) String name,
            String description,
            Boolean active) {
    }

    record CreateSeasonTeamRequest(
            @NotNull UUID teamId,
            @Min(1900) @Max(2100) Integer birthYearMin,
            @Min(1900) @Max(2100) Integer birthYearMax) {
    }

    static final class UpdateSeasonTeamRequest {

        private Optional<@Min(1900) @Max(2100) Integer> birthYearMin;
        private Optional<@Min(1900) @Max(2100) Integer> birthYearMax;
        private Boolean active;

        public Optional<Integer> birthYearMin() {
            return birthYearMin;
        }

        public Optional<Integer> birthYearMax() {
            return birthYearMax;
        }

        public Boolean active() {
            return active;
        }

        public void setBirthYearMin(Integer birthYearMin) {
            this.birthYearMin = Optional.ofNullable(birthYearMin);
        }

        public void setBirthYearMax(Integer birthYearMax) {
            this.birthYearMax = Optional.ofNullable(birthYearMax);
        }

        public void setActive(Boolean active) {
            this.active = active;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record TeamResponse(
            UUID id,
            String name,
            String description,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {

        static TeamResponse from(TeamView view, boolean includeAuditTimestamps) {
            return new TeamResponse(
                    view.id(),
                    view.name(),
                    view.description(),
                    view.active(),
                    includeAuditTimestamps ? view.createdAt() : null,
                    includeAuditTimestamps ? view.updatedAt() : null);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record SeasonTeamResponse(
            UUID seasonTeamId,
            UUID seasonId,
            UUID teamId,
            String name,
            String description,
            Integer birthYearMin,
            Integer birthYearMax,
            boolean active,
            boolean teamActive,
            Instant createdAt,
            Instant updatedAt) {

        static SeasonTeamResponse from(SeasonTeamView view, boolean includeAuditTimestamps) {
            return new SeasonTeamResponse(
                    view.seasonTeamId(),
                    view.seasonId(),
                    view.teamId(),
                    view.name(),
                    view.description(),
                    view.birthYearMin(),
                    view.birthYearMax(),
                    view.active(),
                    view.teamActive(),
                    includeAuditTimestamps ? view.createdAt() : null,
                    includeAuditTimestamps ? view.updatedAt() : null);
        }
    }
}
