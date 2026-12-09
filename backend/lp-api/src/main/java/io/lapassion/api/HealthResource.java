package io.lapassion.api;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.sql.DataSource;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Liveness and readiness probes aligned with contracts/openapi/openapi-v1.yaml. */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {

    public record HealthStatus(String status, String service, String version) {}

    @Inject
    DataSource dataSource;

    @ConfigProperty(name = "quarkus.application.name", defaultValue = "la-passion-api")
    String serviceName;

    @ConfigProperty(name = "quarkus.application.version", defaultValue = "0.1.0-SNAPSHOT")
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
    public Response readiness() {
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement("SELECT 1");
                ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return Response.ok(new HealthStatus("UP", serviceName, serviceVersion)).build();
            }
        } catch (Exception ignored) {
            // Fall through to 503 DOWN
        }
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .entity(new HealthStatus("DOWN", serviceName, serviceVersion))
                .build();
    }
}
