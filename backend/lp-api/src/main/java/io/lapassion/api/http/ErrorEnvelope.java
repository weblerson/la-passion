package io.lapassion.api.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Contract-compliant error envelope wrapping ErrorBody under "error". */
public record ErrorEnvelope(ErrorBody error) {

    public static ErrorEnvelope of(
            String code, String message, String requestId, List<ErrorDetail> details) {
        List<ErrorDetail> normalizedDetails =
                (details == null || details.isEmpty()) ? null : List.copyOf(details);
        return new ErrorEnvelope(new ErrorBody(code, message, requestId, normalizedDetails));
    }

    public record ErrorBody(
            String code,
            String message,
            String requestId,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<ErrorDetail> details) {}

    public record ErrorDetail(String field, String issue) {}
}
