package io.lapassion.persistence.entity;

import io.lapassion.domain.CatalogItem;
import io.lapassion.persistence.GeometrySupport;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.TenantId;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

/** Tenant-isolated JPA entity representing an anchorable destination or catalog item. */
@Entity
@Table(name = "catalog_items")
public class CatalogItemEntity extends PanacheEntityBase {

    @Id
    @Column(name = "item_id", nullable = false, updatable = false)
    public UUID itemId;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @Column(name = "external_item_id", length = 128)
    public String externalItemId;

    @Column(name = "name", nullable = false, length = 200)
    public String name;

    @Column(name = "subtitle", length = 256)
    public String subtitle;

    @Column(name = "category", length = 64)
    public String category;

    @JdbcTypeCode(SqlTypes.GEOGRAPHY)
    @Column(name = "location", columnDefinition = "geography(Point, 4326)")
    public Point location;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes", nullable = false, columnDefinition = "jsonb")
    public Map<String, Object> attributes;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    public CatalogItem toDomain() {
        return new CatalogItem(
                itemId,
                tenantId,
                externalItemId,
                name,
                subtitle,
                category,
                GeometrySupport.toGeoPoint(location),
                attributes);
    }
}
