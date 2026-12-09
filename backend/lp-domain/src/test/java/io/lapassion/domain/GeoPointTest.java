package io.lapassion.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class GeoPointTest {

    @Test
    void acceptsValidManausCoordinatesAndComputesGeodesicDistance() {
        GeoPoint fmm = new GeoPoint(-3.13421, -59.97942);
        GeoPoint studio5 = new GeoPoint(-3.12801, -59.98255);

        double meters = fmm.distanceMetersTo(studio5);

        assertThat(meters).isBetween(700.0, 900.0);
        assertThat(fmm.distanceMetersTo(fmm)).isZero();
    }

    @Test
    void rejectsOutOfRangeOrNonFiniteCoordinates() {
        assertThatThrownBy(() -> new GeoPoint(90.001, 0.0))
                .isInstanceOf(InvalidCoordinatesException.class)
                .extracting(e -> ((DomainValidationException) e).errorCode())
                .isEqualTo("INVALID_COORDINATES");

        assertThatThrownBy(() -> new GeoPoint(0.0, -180.5))
                .isInstanceOf(InvalidCoordinatesException.class);

        assertThatThrownBy(() -> new GeoPoint(Double.NaN, -60.0))
                .isInstanceOf(InvalidCoordinatesException.class);

        assertThatThrownBy(() -> new GeoPoint(-3.0, Double.POSITIVE_INFINITY))
                .isInstanceOf(InvalidCoordinatesException.class);
    }
}
