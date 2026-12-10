package fr.rctarascon.platform.organization.api;

import java.util.UUID;

public record TeamSummary(
        UUID id,
        String name,
        String description,
        boolean active) {
}
