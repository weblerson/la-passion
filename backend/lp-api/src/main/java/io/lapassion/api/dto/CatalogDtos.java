package io.lapassion.api.dto;

import io.lapassion.domain.CatalogItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Catalog resource DTOs matching OpenAPI 3.1 contract. */
public final class CatalogDtos {

    private CatalogDtos() {}

    public record CatalogItemInput(
            @Size(max = 128) String externalItemId,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 256) String subtitle,
            @Size(max = 64) String category,
            @Valid GeoPointDto location,
            Map<String, Object> attributes) {

        public CatalogItem toDomain(UUID tenantId) {
            return new CatalogItem(
                    UUID.randomUUID(),
                    tenantId,
                    externalItemId,
                    name,
                    subtitle,
                    category,
                    location == null ? null : location.toDomain(),
                    attributes);
        }
    }

    public record CatalogItemResponse(
            UUID itemId,
            String externalItemId,
            String name,
            String subtitle,
            String category,
            GeoPointDto location,
            Map<String, Object> attributes) {

        public static CatalogItemResponse fromDomain(CatalogItem item) {
            return new CatalogItemResponse(
                    item.itemId(),
                    item.externalItemId(),
                    item.name(),
                    item.subtitle(),
                    item.category(),
                    GeoPointDto.fromDomain(item.location()),
                    item.attributes());
        }
    }

    public record PaginatedCatalogItemsResponse(
            List<CatalogItemResponse> items, int limit, int offset, long total) {}
}
