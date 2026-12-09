package io.lapassion.api.dto;

import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.InvalidCoordinatesException;
import jakarta.validation.constraints.NotNull;

/** HTTP representation of a WGS84 decimal coordinate pair. */
public record GeoPointDto(@NotNull Double lat, @NotNull Double lon) {

    public GeoPoint toDomain() {
        if (lat == null || lon == null) {
            throw new InvalidCoordinatesException("Both lat and lon must be provided.");
        }
        return new GeoPoint(lat, lon);
    }

    public static GeoPointDto fromDomain(GeoPoint point) {
        return point == null ? null : new GeoPointDto(point.lat(), point.lon());
    }
}
