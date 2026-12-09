package io.lapassion.persistence.repository;

import io.lapassion.domain.GeoPoint;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Safe coercion helpers for PostgreSQL native query result tuples. */
final class PersistenceMappingSupport {

    private PersistenceMappingSupport() {}

    static UUID toUuid(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(value.toString());
    }

    static Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof OffsetDateTime odt) {
            return odt.toInstant();
        }
        if (value instanceof Timestamp ts) {
            return ts.toInstant();
        }
        return Instant.parse(value.toString());
    }

    static Integer toInteger(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }

    static Double toDouble(Object value) {
        return value == null ? null : ((Number) value).doubleValue();
    }

    static boolean toBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value != null && Boolean.parseBoolean(value.toString());
    }

    static GeoPoint toGeoPoint(Object latRaw, Object lonRaw) {
        Double lat = toDouble(latRaw);
        Double lon = toDouble(lonRaw);
        if (lat == null || lon == null) {
            return null;
        }
        return new GeoPoint(lat, lon);
    }
}
