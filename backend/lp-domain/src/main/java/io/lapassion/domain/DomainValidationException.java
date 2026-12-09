package io.lapassion.domain;

/** Raised when a domain entity or value object violates a contract invariant. */
public class DomainValidationException extends IllegalArgumentException {
    private final String errorCode;

    public DomainValidationException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
