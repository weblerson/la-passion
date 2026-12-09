package io.lapassion.domain;

import java.util.Objects;

/**
 * Immutable WGS84 geographic coordinate pair (latitude/longitude in decimal degrees).
 * Replaces v1.0's broken integer lat/lon representation.
 */
public record GeoPoint(double lat, double lon) {
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    public GeoPoint {
        if (!Double.isFinite(lat) || lat < -90.0 || lat > 90.0) {
            throw new InvalidCoordinatesException("Latitude must be finite and within [-90.0, 90.0]: " + lat);
        }
        if (!Double.isFinite(lon) || lon < -180.0 || lon > 180.0) {
            throw new InvalidCoordinatesException("Longitude must be finite and within [-180.0, 180.0]: " + lon);
        }
    }

    /** Computes geodesic Haversine distance in meters to another WGS84 coordinate. */
    public double distanceMetersTo(GeoPoint other) {
        Objects.requireNonNull(other, "other coordinate must not be null");
        double lat1 = Math.toRadians(this.lat);
        double lat2 = Math.toRadians(other.lat);
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(other.lon - this.lon);

        double sinLat = Math.sin(dLat / 2.0);
        double sinLon = Math.sin(dLon / 2.0);
        double a = (sinLat * sinLat) + Math.cos(lat1) * Math.cos(lat2) * (sinLon * sinLon);
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1.0 - a)));
        return EARTH_RADIUS_METERS * c;
    }
}
