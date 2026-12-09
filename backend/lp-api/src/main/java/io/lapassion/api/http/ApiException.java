package io.lapassion.api.http;

import java.util.List;

/** Typed HTTP API exception carrying OpenAPI ErrorEnvelope status and code. */
public class ApiException extends RuntimeException {

    private final int status;
    private final String code;
    private final List<ErrorEnvelope.ErrorDetail> details;

    public ApiException(int status, String code, String message) {
        this(status, code, message, List.of());
    }

    public ApiException(
            int status, String code, String message, List<ErrorEnvelope.ErrorDetail> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details == null ? List.of() : List.copyOf(details);
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public List<ErrorEnvelope.ErrorDetail> details() {
        return details;
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(401, "UNAUTHORIZED", message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(403, "FORBIDDEN", message);
    }

    public static ApiException validation(String message) {
        return new ApiException(400, "VALIDATION_ERROR", message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(404, "NOT_FOUND", message);
    }
}
