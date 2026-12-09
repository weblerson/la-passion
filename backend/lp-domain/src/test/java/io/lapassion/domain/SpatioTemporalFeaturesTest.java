package io.lapassion.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class SpatioTemporalFeaturesTest {

    @Test
    void cyclicalTimeRespectsMidnightWrapAroundAndLocalTimezone() {
        // 23:55 Manaus (UTC-4) -> 03:55Z, 00:05 Manaus -> 04:05Z
        RequestContext late = new RequestContext(
                Instant.parse("2026-12-08T03:55:00Z"), "America/Manaus", null, null, null, null);
        RequestContext early = new RequestContext(
                Instant.parse("2026-12-09T04:05:00Z"), "America/Manaus", null, null, null, null);

        SpatioTemporalFeatures.TemporalVector vLate = SpatioTemporalFeatures.encode(late, null);
        SpatioTemporalFeatures.TemporalVector vEarly = SpatioTemporalFeatures.encode(early, null);

        assertEquals(23, vLate.hourOfDay());
        assertEquals(0, vEarly.hourOfDay());
        assertEquals(10, SpatioTemporalFeatures.cyclicalTimeDistanceMinutes(vLate.minuteOfDay(), vEarly.minuteOfDay()));
        assertTrue(SpatioTemporalFeatures.cyclicalTimeSimilarity(vLate.minuteOfDay(), vEarly.minuteOfDay()) > 0.99);
    }

    @Test
    void exponentialDecayHalvesAtHalfLifeAndProximityScoresManausCoordinates() {
        Instant t0 = Instant.parse("2026-11-01T12:00:00Z");
        Instant tHalf = Instant.parse("2026-12-01T12:00:00Z");
        assertEquals(0.5, SpatioTemporalFeatures.exponentialDecay(t0, tHalf, 30.0), 1e-6);

        GeoPoint teatro = new GeoPoint(-3.13029, -60.02342);
        GeoPoint nearby = new GeoPoint(-3.13090, -60.02310);
        GeoPoint pontaNegra = new GeoPoint(-3.06639, -60.10514);

        double nearScore = SpatioTemporalFeatures.geodesicProximityScore(teatro, nearby, 2000.0);
        double farScore = SpatioTemporalFeatures.geodesicProximityScore(teatro, pontaNegra, 2000.0);
        assertTrue(nearScore > farScore);
        assertEquals(0.5, SpatioTemporalFeatures.geodesicProximityScore(null, pontaNegra, 2000.0));
    }
}
