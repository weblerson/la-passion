package io.lapassion.domain;

import java.util.Objects;

final class ValidationSupport {
    private ValidationSupport() {}

    static String requireBoundedText(String value, String fieldName, int minLen, int maxLen) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException("VALIDATION_ERROR", fieldName + " must not be blank.");
        }
        String trimmed = value.trim();
        if (trimmed.length() < minLen || trimmed.length() > maxLen) {
            throw new DomainValidationException(
                    "VALIDATION_ERROR",
                    fieldName + " length must be between " + minLen + " and " + maxLen + " characters.");
        }
        return trimmed;
    }

    static String optionalBoundedText(String value, String fieldName, int maxLen) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLen) {
            throw new DomainValidationException(
                    "VALIDATION_ERROR",
                    fieldName + " length must not exceed " + maxLen + " characters.");
        }
        return trimmed;
    }

    static <T> T requireNonNull(T value, String fieldName) {
        return Objects.requireNonNull(value, fieldName + " must not be null.");
    }
}
