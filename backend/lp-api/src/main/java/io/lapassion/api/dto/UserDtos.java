package io.lapassion.api.dto;

import io.lapassion.domain.EndUser;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** User resource DTOs matching OpenAPI 3.1 contract. */
public final class UserDtos {

    private UserDtos() {}

    public record UpsertUserRequest(
            @NotBlank @Size(max = 128) String externalUserId,
            @Size(max = 128) String displayLabel,
            @Size(max = 64) String defaultTimezone) {}

    public record EndUserResponse(
            UUID userId,
            String externalUserId,
            String displayLabel,
            String defaultTimezone,
            Instant createdAt) {

        public static EndUserResponse fromDomain(EndUser user) {
            return new EndUserResponse(
                    user.userId(),
                    user.externalUserId(),
                    user.displayLabel(),
                    user.defaultTimezone(),
                    user.createdAt());
        }
    }

    public record PaginatedUsersResponse(
            java.util.List<EndUserResponse> items, int limit, int offset, long total) {}
}
