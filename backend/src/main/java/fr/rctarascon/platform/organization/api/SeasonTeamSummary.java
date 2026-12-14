package fr.rctarascon.platform.organization.api;

import java.util.UUID;

public record SeasonTeamSummary(
        UUID id,
        UUID seasonId,
        UUID teamId,
        String teamName,
        String teamDescription,
        Integer birthYearMin,
        Integer birthYearMax,
        boolean active,
        boolean teamActive) {
}
