package io.lapassion.domain;

/** Raised when WGS84 latitude or longitude values are non-finite or out of bounds. */
public final class InvalidCoordinatesException extends DomainValidationException {
    public InvalidCoordinatesException(String message) {
        super("INVALID_COORDINATES", message);
    }
}
