package io.lapassion.api;

import io.lapassion.api.dto.RecommendationDtos;
import io.lapassion.api.dto.UserDtos;
import io.lapassion.api.http.ApiException;
import io.lapassion.api.service.RecommendationService;
import io.lapassion.api.service.ServingProfileCache;
import io.lapassion.domain.EndUser;
import io.lapassion.engine.api.UserRepositoryPort;
import io.lapassion.persistence.TenantContext;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.UUID;

/** Tenant-scoped end-user management and LGPD/GDPR erasure endpoints (/v1/users). */
@Path("/v1/users")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {

    private final TenantContext tenantContext;
    private final UserRepositoryPort userRepository;
    private final RecommendationService recommendationService;
    private final ServingProfileCache profileCache;

    @Inject
    public UserResource(
            TenantContext tenantContext,
            UserRepositoryPort userRepository,
            RecommendationService recommendationService,
            ServingProfileCache profileCache) {
        this.tenantContext = tenantContext;
        this.userRepository = userRepository;
        this.recommendationService = recommendationService;
        this.profileCache = profileCache;
    }

    @POST
    @RunOnVirtualThread
    public Response upsertUser(@NotNull @Valid UserDtos.UpsertUserRequest request) {
        UUID tenantId = tenantContext.requireTenantId();
        UserRepositoryPort.UpsertUserOutcome outcome =
                userRepository.upsert(
                        tenantId,
                        request.externalUserId(),
                        request.displayLabel(),
                        request.defaultTimezone());
        int status = outcome.created() ? 201 : 200;
        return Response.status(status)
                .entity(UserDtos.EndUserResponse.fromDomain(outcome.user()))
                .build();
    }

    @GET
    @RunOnVirtualThread
    public UserDtos.PaginatedUsersResponse listUsers(
            @QueryParam("limit") @DefaultValue("50") @Min(1) @Max(200) int limit,
            @QueryParam("offset") @DefaultValue("0") @Min(0) int offset) {
        UUID tenantId = tenantContext.requireTenantId();
        List<UserDtos.EndUserResponse> items =
                userRepository.list(tenantId, limit, offset).stream()
                        .map(UserDtos.EndUserResponse::fromDomain)
                        .toList();
        long total = userRepository.count(tenantId);
        return new UserDtos.PaginatedUsersResponse(items, limit, offset, total);
    }

    @GET
    @Path("/{external_user_id}")
    @RunOnVirtualThread
    public UserDtos.EndUserResponse getUser(
            @PathParam("external_user_id") String externalUserId) {
        UUID tenantId = tenantContext.requireTenantId();
        EndUser user =
                userRepository
                        .findByExternalId(tenantId, externalUserId)
                        .orElseThrow(
                                () ->
                                        ApiException.notFound(
                                                "User not found: " + externalUserId));
        return UserDtos.EndUserResponse.fromDomain(user);
    }

    @DELETE
    @Path("/{external_user_id}")
    @RunOnVirtualThread
    public Response eraseUser(@PathParam("external_user_id") String externalUserId) {
        UUID tenantId = tenantContext.requireTenantId();
        boolean erased = userRepository.deleteAllUserData(tenantId, externalUserId);
        if (!erased) {
            throw ApiException.notFound("User not found: " + externalUserId);
        }
        profileCache.invalidateUserProfile(tenantId, externalUserId);
        profileCache.invalidateUserFeedback(tenantId, externalUserId);
        return Response.noContent().build();
    }

    @GET
    @Path("/{external_user_id}/clusters")
    @RunOnVirtualThread
    public RecommendationDtos.UserClustersResponse getUserClusters(
            @PathParam("external_user_id") String externalUserId) {
        UUID tenantId = tenantContext.requireTenantId();
        return recommendationService.inspectUserClusters(tenantId, externalUserId);
    }
}
