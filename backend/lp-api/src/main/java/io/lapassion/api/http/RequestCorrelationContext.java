package io.lapassion.api.http;

import jakarta.enterprise.context.RequestScoped;
import java.util.UUID;

/** Holds the per-request correlation ID propagated through logs, responses, and error envelopes. */
@RequestScoped
public class RequestCorrelationContext {

    private String requestId;

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String requestId() {
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        return requestId;
    }
}
