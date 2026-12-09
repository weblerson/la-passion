package io.lapassion.persistence;

import io.lapassion.domain.GeoPoint;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/** Converts between pure-Java WGS84 GeoPoint records and JTS PostGIS Points (SRID 4326). */
public final class GeometrySupport {

    private static final GeometryFactory WGS84_FACTORY =
            new GeometryFactory(new PrecisionModel(), 4326);

    private GeometrySupport() {}

    public static Point toJtsPoint(GeoPoint point) {
        if (point == null) {
            return null;
        }
        // PostGIS/JTS uses (x = longitude, y = latitude)
        Point jtsPoint = WGS84_FACTORY.createPoint(new Coordinate(point.lon(), point.lat()));
        jtsPoint.setSRID(4326);
        return jtsPoint;
    }

    public static GeoPoint toGeoPoint(Point point) {
        if (point == null) {
            return null;
        }
        return new GeoPoint(point.getY(), point.getX());
    }
}
