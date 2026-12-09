package io.lapassion.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Temporal and situational context attached to behavioral events and queries.
 * Resolves local clock time from IANA timezone or UTC offset to keep routines aligned
 * with user behavior rather than server UTC.
 */
public record RequestContext(
        Instant occurredAt,
        String timezone,
        Integer utcOffsetMinutes,
        GeoPoint origin,
        String channel,
        Map<String, Object> extra) {

    public RequestContext {
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        timezone = ValidationSupport.optionalBoundedText(timezone, "timezone", 64);
        if (timezone != null) {
            try {
                ZoneId.of(timezone);
            } catch (Exception ex) {
                throw new DomainValidationException("VALIDATION_ERROR", "Invalid IANA timezone: " + timezone);
            }
        }
        if (utcOffsetMinutes != null && (utcOffsetMinutes < -720 || utcOffsetMinutes > 840)) {
            throw new DomainValidationException(
                    "VALIDATION_ERROR",
                    "utcOffsetMinutes must be within [-720, +840]: " + utcOffsetMinutes);
        }
        channel = ValidationSupport.optionalBoundedText(channel, "channel", 64);
        extra = extra == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(extra));
    }

    /** Resolves the effective ZoneId (IANA timezone, explicit offset, or fallback UTC). */
    public ZoneId resolveZoneId(String fallbackTimezone) {
        if (timezone != null) {
            return ZoneId.of(timezone);
        }
        if (utcOffsetMinutes != null) {
            return ZoneOffset.ofTotalSeconds(utcOffsetMinutes * 60);
        }
        if (fallbackTimezone != null && !fallbackTimezone.isBlank()) {
            return ZoneId.of(fallbackTimezone.trim());
        }
        return ZoneOffset.UTC;
    }

    public LocalDateTime localDateTime(String fallbackTimezone) {
        return LocalDateTime.ofInstant(occurredAt, resolveZoneId(fallbackTimezone));
    }

    /** Minute of local day in [0, 1439]. */
    public int minuteOfDay(String fallbackTimezone) {
        LocalDateTime local = localDateTime(fallbackTimezone);
        return local.getHour() * 60 + local.getMinute();
    }

    /** ISO day of week in [1 (Monday), 7 (Sunday)]. */
    public int dayOfWeek(String fallbackTimezone) {
        return localDateTime(fallbackTimezone).getDayOfWeek().getValue();
    }

    public boolean isWeekend(String fallbackTimezone) {
        DayOfWeek dow = localDateTime(fallbackTimezone).getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }
}
