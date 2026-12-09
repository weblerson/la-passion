package io.lapassion.api;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Liveness and readiness probes aligned with contracts/openapi/openapi-v1.yaml. */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {

    public record HealthStatus(String status, String service, String version) {}

    @ConfigProperty(name = "quarkus.application.name", defaultValue = "la-passion-api")
    String serviceName;

    @ConfigProperty(name = "quarkus.application.version", defaultValue = "0.0.1-SNAPSHOT")
    String serviceVersion;

    @GET
    @Path("/healthz")
    @RunOnVirtualThread
    public HealthStatus liveness() {
        return new HealthStatus("UP", serviceName, serviceVersion);
    }

    @GET
    @Path("/readyz")
    @RunOnVirtualThread
    public HealthStatus readiness() {
        return new HealthStatus("UP", serviceName, serviceVersion);
    }
}
