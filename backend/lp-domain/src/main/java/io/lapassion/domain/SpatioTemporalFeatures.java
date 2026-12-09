package io.lapassion.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Pure-Java spatio-temporal feature extraction utilities:
 * local-clock cyclical encodings (sin/cos), midnight-safe wrap-around angular distances,
 * Haversine geodesic proximity, and exponential recency decay.
 */
public final class SpatioTemporalFeatures {

    public static final double MINUTES_IN_DAY = 1440.0;
    public static final double DAYS_IN_WEEK = 7.0;

    private SpatioTemporalFeatures() {}

    /** Normalized local-time cyclical representation for ML clustering and scoring. */
    public record TemporalVector(
            int minuteOfDay,
            int dayOfWeek,
            boolean weekend,
            double sinTime,
            double cosTime,
            double sinDow,
            double cosDow) {

        public int hourOfDay() {
            return minuteOfDay / 60;
        }
    }

    public static TemporalVector encode(RequestContext context, String fallbackTimezone) {
        Objects.requireNonNull(context, "context must not be null.");
        int minute = context.minuteOfDay(fallbackTimezone);
        int dow = context.dayOfWeek(fallbackTimezone);
        boolean weekend = context.isWeekend(fallbackTimezone);

        double angleTime = 2.0 * Math.PI * (minute / MINUTES_IN_DAY);
        double angleDow = 2.0 * Math.PI * ((dow - 1) / DAYS_IN_WEEK);
        return new TemporalVector(
                minute,
                dow,
                weekend,
                Math.sin(angleTime),
                Math.cos(angleTime),
                Math.sin(angleDow),
                Math.cos(angleDow));
    }

    /** Normalized [0.0, 1.0] similarity respecting 24-hour midnight wrap-around continuity. */
    public static double cyclicalTimeSimilarity(int minuteA, int minuteB) {
        double thetaA = 2.0 * Math.PI * (minuteA / MINUTES_IN_DAY);
        double thetaB = 2.0 * Math.PI * (minuteB / MINUTES_IN_DAY);
        return (Math.cos(thetaA - thetaB) + 1.0) / 2.0;
    }

    /** Shortest angular distance in minutes between two times of day in [0, 720]. */
    public static int cyclicalTimeDistanceMinutes(int minuteA, int minuteB) {
        int a = Math.floorMod(minuteA, (int) MINUTES_IN_DAY);
        int b = Math.floorMod(minuteB, (int) MINUTES_IN_DAY);
        int diff = Math.abs(a - b);
        return Math.min(diff, (int) MINUTES_IN_DAY - diff);
    }

    /** Normalized [0.0, 1.0] similarity over ISO day-of-week [1..7]. */
    public static double cyclicalDaySimilarity(int dowA, int dowB) {
        double thetaA = 2.0 * Math.PI * ((dowA - 1) / DAYS_IN_WEEK);
        double thetaB = 2.0 * Math.PI * ((dowB - 1) / DAYS_IN_WEEK);
        return (Math.cos(thetaA - thetaB) + 1.0) / 2.0;
    }

    public static double weekendAffinity(boolean weekendA, boolean weekendB) {
        return weekendA == weekendB ? 1.0 : 0.35;
    }

    /** Exponential half-life recency weight w(dt) = exp(-ln(2) * dtDays / halfLifeDays). */
    public static double exponentialDecay(
            Instant eventTime, Instant queryTime, double halfLifeDays) {
        Objects.requireNonNull(eventTime, "eventTime must not be null.");
        Objects.requireNonNull(queryTime, "queryTime must not be null.");
        if (!Double.isFinite(halfLifeDays) || halfLifeDays <= 0.0) {
            throw new DomainValidationException(
                    "VALIDATION_ERROR", "halfLifeDays must be finite and > 0: " + halfLifeDays);
        }
        long seconds = Math.max(0L, Duration.between(eventTime, queryTime).toSeconds());
        double days = seconds / 86_400.0;
        double lambda = Math.log(2.0) / halfLifeDays;
        return Math.exp(-lambda * days);
    }

    /** Haversine distance in meters, or -1.0 if either point is absent. */
    public static double distanceMetersOrUnset(GeoPoint a, GeoPoint b) {
        if (a == null || b == null) {
            return -1.0;
        }
        return a.distanceMetersTo(b);
    }

    /** Exponential geodesic proximity affinity in (0.0, 1.0], neutral 0.5 if coordinates absent. */
    public static double geodesicProximityScore(
            GeoPoint origin, GeoPoint target, double scaleMeters) {
        if (origin == null || target == null) {
            return 0.5;
        }
        double meters = origin.distanceMetersTo(target);
        return Math.exp(-meters / Math.max(1.0, scaleMeters));
    }

    /** Computes circular mean hour in [0, 23] from unit-circle sin/cos weighted sums. */
    public static int circularMeanHour(double weightedSinSum, double weightedCosSum) {
        if (weightedSinSum == 0.0 && weightedCosSum == 0.0) {
            return 0;
        }
        double angle = Math.atan2(weightedSinSum, weightedCosSum);
        if (angle < 0.0) {
            angle += 2.0 * Math.PI;
        }
        int minute = (int) Math.round((angle / (2.0 * Math.PI)) * MINUTES_IN_DAY);
        return Math.floorMod(minute, (int) MINUTES_IN_DAY) / 60;
    }

    /** Computes circular mean ISO day of week in [1, 7] from sin/cos weighted sums. */
    public static int circularMeanDayOfWeek(double weightedSinSum, double weightedCosSum) {
        if (weightedSinSum == 0.0 && weightedCosSum == 0.0) {
            return 1;
        }
        double angle = Math.atan2(weightedSinSum, weightedCosSum);
        if (angle < 0.0) {
            angle += 2.0 * Math.PI;
        }
        int zeroBased = (int) Math.round((angle / (2.0 * Math.PI)) * DAYS_IN_WEEK);
        return Math.floorMod(zeroBased, 7) + 1;
    }
}
