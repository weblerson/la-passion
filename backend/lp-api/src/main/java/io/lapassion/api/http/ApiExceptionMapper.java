package io.lapassion.api.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.lapassion.domain.DomainValidationException;
import io.lapassion.domain.InvalidCoordinatesException;
import io.lapassion.domain.TenantIsolationViolationException;
import jakarta.inject.Inject;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Global REST exception mapper emitting contract-compliant ErrorEnvelope JSON with X-Request-Id. */
public class ApiExceptionMapper {

    private static final Logger LOG = Logger.getLogger(ApiExceptionMapper.class);

    private final RequestCorrelationContext correlationContext;

    @Inject
    public ApiExceptionMapper(RequestCorrelationContext correlationContext) {
        this.correlationContext = correlationContext;
    }

    @ServerExceptionMapper
    public Response mapApiException(ApiException ex) {
        return errorResponse(ex.status(), ex.code(), ex.getMessage(), ex.details());
    }

    @ServerExceptionMapper
    public Response mapInvalidCoordinates(InvalidCoordinatesException ex) {
        return errorResponse(400, ex.errorCode(), ex.getMessage(), List.of());
    }

    @ServerExceptionMapper
    public Response mapDomainValidation(DomainValidationException ex) {
        int status =
                switch (ex.errorCode()) {
                    case "NOT_FOUND" -> 404;
                    case "CONFLICT" -> 409;
                    case "UNAUTHORIZED" -> 401;
                    case "FORBIDDEN" -> 403;
                    default -> 400;
                };
        return errorResponse(status, ex.errorCode(), ex.getMessage(), List.of());
    }

    @ServerExceptionMapper
    public Response mapTenantIsolation(TenantIsolationViolationException ex) {
        return errorResponse(403, "FORBIDDEN", ex.getMessage(), List.of());
    }

    @ServerExceptionMapper
    public Response mapConstraintViolation(ConstraintViolationException ex) {
        List<ErrorEnvelope.ErrorDetail> details =
                ex.getConstraintViolations().stream()
                        .map(ApiExceptionMapper::toDetail)
                        .toList();
        return errorResponse(400, "VALIDATION_ERROR", "Request validation failed.", details);
    }

    @ServerExceptionMapper
    public Response mapBadRequest(BadRequestException ex) {
        return errorResponse(400, "VALIDATION_ERROR", ex.getMessage(), List.of());
    }

    @ServerExceptionMapper
    public Response mapJsonProcessing(JsonProcessingException ex) {
        return errorResponse(400, "VALIDATION_ERROR", "Malformed request payload.", List.of());
    }

    @ServerExceptionMapper
    public Response mapIllegalArgument(IllegalArgumentException ex) {
        return errorResponse(400, "VALIDATION_ERROR", ex.getMessage(), List.of());
    }

    @ServerExceptionMapper
    public Response mapNotFound(NotFoundException ex) {
        return errorResponse(404, "NOT_FOUND", "Resource not found.", List.of());
    }

    @ServerExceptionMapper
    public Response mapUnexpected(Throwable ex) {
        String requestId = correlationContext.requestId();
        LOG.errorf(ex, "Unhandled API error [request_id=%s]", requestId);
        return errorResponse(500, "INTERNAL_ERROR", "Internal server error.", List.of());
    }

    private Response errorResponse(
            int status, String code, String message, List<ErrorEnvelope.ErrorDetail> details) {
        String requestId = correlationContext.requestId();
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .header(RequestCorrelationFilter.HEADER_REQUEST_ID, requestId)
                .entity(ErrorEnvelope.of(code, message, requestId, details))
                .build();
    }

    private static ErrorEnvelope.ErrorDetail toDetail(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath() == null ? "" : violation.getPropertyPath().toString();
        return new ErrorEnvelope.ErrorDetail(path, violation.getMessage());
    }
}
