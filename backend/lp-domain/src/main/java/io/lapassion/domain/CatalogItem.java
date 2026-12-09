package io.lapassion.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Recommendable target (mobility destination, product, merchant, or routine action). */
public record CatalogItem(
        UUID itemId,
        UUID tenantId,
        String externalItemId,
        String name,
        String subtitle,
        String category,
        GeoPoint location,
        Map<String, Object> attributes) {

    public CatalogItem {
        ValidationSupport.requireNonNull(itemId, "itemId");
        ValidationSupport.requireNonNull(tenantId, "tenantId");
        externalItemId = ValidationSupport.optionalBoundedText(externalItemId, "externalItemId", 128);
        name = ValidationSupport.requireBoundedText(name, "name", 1, 200);
        subtitle = ValidationSupport.optionalBoundedText(subtitle, "subtitle", 256);
        category = ValidationSupport.optionalBoundedText(category, "category", 64);
        attributes = attributes == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
    }
}
