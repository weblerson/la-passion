package io.lapassion.api.http;

import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.ext.Provider;
import java.util.UUID;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;

/** Propagates or generates X-Request-Id across incoming requests and outgoing HTTP responses. */
@Provider
public class RequestCorrelationFilter {

    public static final String HEADER_REQUEST_ID = "X-Request-Id";

    private final RequestCorrelationContext correlationContext;

    @Inject
    public RequestCorrelationFilter(RequestCorrelationContext correlationContext) {
        this.correlationContext = correlationContext;
    }

    @ServerRequestFilter(priority = Priorities.AUTHENTICATION - 100)
    public void captureRequestId(ContainerRequestContext requestContext) {
        String incoming = requestContext.getHeaderString(HEADER_REQUEST_ID);
        String resolved;
        if (incoming != null && !incoming.isBlank() && incoming.trim().length() <= 128) {
            resolved = incoming.trim();
        } else {
            resolved = UUID.randomUUID().toString();
        }
        correlationContext.setRequestId(resolved);
    }

    @ServerResponseFilter
    public void attachRequestId(ContainerResponseContext responseContext) {
        if (!responseContext.getHeaders().containsKey(HEADER_REQUEST_ID)) {
            responseContext.getHeaders().putSingle(HEADER_REQUEST_ID, correlationContext.requestId());
        }
    }
}
