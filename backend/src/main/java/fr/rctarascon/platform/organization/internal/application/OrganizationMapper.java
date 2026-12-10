package fr.rctarascon.platform.organization.internal.application;

import fr.rctarascon.platform.organization.api.ClubFunctionSummary;
import fr.rctarascon.platform.organization.api.SeasonStatus;
import fr.rctarascon.platform.organization.api.SeasonSummary;
import fr.rctarascon.platform.organization.api.SeasonTeamSummary;
import fr.rctarascon.platform.organization.internal.domain.BirthYearRange;
import fr.rctarascon.platform.organization.internal.domain.ClubFunctionEntity;
import fr.rctarascon.platform.organization.internal.domain.SeasonEntity;
import fr.rctarascon.platform.organization.internal.domain.SeasonTeamEntity;
import fr.rctarascon.platform.organization.internal.domain.TeamEntity;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class OrganizationMapper {

    private OrganizationMapper() {
    }

    public static SeasonSummary toSummary(SeasonEntity entity) {
        return new SeasonSummary(
                entity.getId(),
                entity.getName(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getStatus());
    }

    public static SeasonView toView(SeasonEntity entity) {
        return new SeasonView(
                entity.getId(),
                entity.getName(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public static TeamView toView(TeamEntity entity) {
        return new TeamView(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public static SeasonTeamSummary toSummary(SeasonTeamEntity entity) {
        return new SeasonTeamSummary(
                entity.getId(),
                entity.getSeason().getId(),
                entity.getTeam().getId(),
                entity.getTeam().getName(),
                entity.getTeam().getDescription(),
                BirthYearRange.toInteger(entity.getBirthYearMin()),
                BirthYearRange.toInteger(entity.getBirthYearMax()),
                entity.isActive(),
                entity.getTeam().isActive());
    }

    public static SeasonTeamView toView(SeasonTeamEntity entity) {
        return new SeasonTeamView(
                entity.getId(),
                entity.getSeason().getId(),
                entity.getTeam().getId(),
                entity.getTeam().getName(),
                entity.getTeam().getDescription(),
                BirthYearRange.toInteger(entity.getBirthYearMin()),
                BirthYearRange.toInteger(entity.getBirthYearMax()),
                entity.isActive(),
                entity.getTeam().isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public static ClubFunctionSummary toSummary(ClubFunctionEntity entity) {
        return new ClubFunctionSummary(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive());
    }

    public static ClubFunctionView toView(ClubFunctionEntity entity) {
        return new ClubFunctionView(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public record SeasonView(
            UUID id,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            SeasonStatus status,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record TeamView(
            UUID id,
            String name,
            String description,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record SeasonTeamView(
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
    }

    public record ClubFunctionView(
            UUID id,
            String name,
            String description,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
