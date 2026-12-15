package fr.rctarascon.platform.website.internal.domain;

import fr.rctarascon.platform.shared.web.InvalidRequestException;
import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

public final class WebsiteValidation {

    private static final String MEDIA_PREFIX = "/media/";
    private static final int MAX_PAGINATION_SIZE = 50;
    private static final int MAX_URL_LENGTH = 500;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$");

    private WebsiteValidation() {
    }

    public static String normalizeRequired(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " must not be blank.");
        }
        String trimmed = value.strip();
        if (trimmed.length() > maxLength) {
            throw new InvalidRequestException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String normalizeOptional(String value, String fieldName, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw new InvalidRequestException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String validateWebsiteUrl(String raw) {
        String normalized = normalizeOptional(raw, "websiteUrl", MAX_URL_LENGTH);
        if (normalized == null) {
            return null;
        }
        rejectWhitespaceOrControlChars(normalized, "websiteUrl");
        URI uri = parseHttpsUri(normalized, "websiteUrl");
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new InvalidRequestException("websiteUrl must be a valid https:// URL with a host.");
        }
        return normalized;
    }

    public static String validateEmail(String raw, String fieldName) {
        String normalized = normalizeOptional(raw, fieldName, MAX_EMAIL_LENGTH);
        if (normalized == null) {
            return null;
        }
        rejectWhitespaceOrControlChars(normalized, fieldName);
        if (normalized.contains("..") || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new InvalidRequestException(fieldName + " must be a valid email address.");
        }
        return normalized;
    }

    public static String validateImageRef(String raw, String fieldName) {
        String normalized = normalizeOptional(raw, fieldName, MAX_URL_LENGTH);
        if (normalized == null) {
            return null;
        }
        rejectWhitespaceOrControlChars(normalized, fieldName);
        if (normalized.contains("..") || normalized.contains("\\")) {
            throw new InvalidRequestException(fieldName + " contains a forbidden path sequence.");
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        if (lower.startsWith("javascript:")
                || lower.startsWith("data:")
                || lower.startsWith("file:")
                || lower.startsWith("http:")) {
            throw new InvalidRequestException(fieldName + " uses a forbidden URI scheme.");
        }
        if (normalized.startsWith(MEDIA_PREFIX)) {
            if (normalized.length() <= MEDIA_PREFIX.length()) {
                throw new InvalidRequestException(fieldName + " must point to a valid /media/ path.");
            }
            return normalized;
        }
        if (lower.startsWith("https://")) {
            URI uri = parseHttpsUri(normalized, fieldName);
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new InvalidRequestException(fieldName + " must be a valid https:// URL with a host.");
            }
            return normalized;
        }
        throw new InvalidRequestException(fieldName + " must be a /media/ relative path or an https:// URL.");
    }

    public static void validateImageAltRule(String imageRef, String imageAlt, String altFieldName) {
        if (imageRef != null && (imageAlt == null || imageAlt.isBlank())) {
            throw new InvalidRequestException(
                    altFieldName + " is required when an image reference is provided (RGAA 1.1).");
        }
    }

    public static void validatePagination(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page must be greater than or equal to 0.");
        }
        if (size < 1 || size > MAX_PAGINATION_SIZE) {
            throw new InvalidRequestException("size must be between 1 and " + MAX_PAGINATION_SIZE + ".");
        }
    }

    private static void rejectWhitespaceOrControlChars(String value, String fieldName) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c) || Character.isISOControl(c)) {
                throw new InvalidRequestException(fieldName + " must not contain whitespace or control characters.");
            }
        }
    }

    private static URI parseHttpsUri(String value, String fieldName) {
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException(fieldName + " is not a valid URL.");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new InvalidRequestException(fieldName + " must use the https:// scheme.");
        }
        return uri;
    }
}
