package io.lapassion.domain;

/** Raised when cross-tenant data crosses a tenant boundary check. */
public final class TenantIsolationViolationException extends RuntimeException {
    public TenantIsolationViolationException(String message) {
        super(message);
    }
}
