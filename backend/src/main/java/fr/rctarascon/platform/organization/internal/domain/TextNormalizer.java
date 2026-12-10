package fr.rctarascon.platform.organization.internal.domain;

import fr.rctarascon.platform.shared.web.InvalidRequestException;

public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalizeRequiredName(String raw, String fieldName, int maxLength) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidRequestException(fieldName + " must not be blank.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > maxLength) {
            throw new InvalidRequestException(
                    fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String normalizeOptionalDescription(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
