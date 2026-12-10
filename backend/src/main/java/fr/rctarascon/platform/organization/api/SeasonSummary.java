package fr.rctarascon.platform.organization.api;

import java.time.LocalDate;
import java.util.UUID;

public record SeasonSummary(
        UUID id,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        SeasonStatus status) {
}
