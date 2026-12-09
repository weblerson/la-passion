package io.lapassion.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DomainValidationTest {

    @Test
    void resolvesLocalClockTimeInUserTimezone() {
        // 2026-12-09T11:32:00Z is 07:32 in America/Manaus (UTC-4) on Wednesday (day 3)
        RequestContext context = new RequestContext(
                Instant.parse("2026-12-09T11:32:00Z"),
                "America/Manaus",
                null,
                new GeoPoint(-3.09145, -60.02310),
                "rides",
                null);

        assertThat(context.minuteOfDay(null)).isEqualTo(7 * 60 + 32);
        assertThat(context.dayOfWeek(null)).isEqualTo(3);
        assertThat(context.isWeekend(null)).isFalse();
    }

    @Test
    void enforcesTenantAndEntityBounds() {
        UUID tenantId = UUID.randomUUID();
        Tenant tenant = new Tenant(
                tenantId,
                "manaustransit-demo",
                "Manaus Transit Demo",
                TenantVertical.MOBILITY,
                TenantStatus.ACTIVE,
                365,
                Instant.now());

        assertThat(tenant.slug()).isEqualTo("manaustransit-demo");

        assertThatThrownBy(() -> new Tenant(
                tenantId,
                "Invalid Slug!",
                "Bad",
                TenantVertical.MOBILITY,
                TenantStatus.ACTIVE,
                365,
                Instant.now()))
                .isInstanceOf(DomainValidationException.class);

        assertThatThrownBy(() -> new ScoredRecommendation(
                1,
                UUID.randomUUID(),
                "x",
                "Item",
                null,
                null,
                null,
                1.05,
                ConfidenceLevel.HIGH,
                null))
                .isInstanceOf(DomainValidationException.class);
    }
}
