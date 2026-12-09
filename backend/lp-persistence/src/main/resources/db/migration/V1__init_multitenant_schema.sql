-- La Passion 2.0 Initial Multi-Tenant Spatio-Temporal Schema (PostGIS)
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE tenants (
    tenant_id UUID PRIMARY KEY,
    slug VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    vertical VARCHAR(32) NOT NULL,
    status VARCHAR(16) NOT NULL,
    retention_days INT NOT NULL CHECK (retention_days >= 7),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE tenant_api_keys (
    key_id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(tenant_id) ON DELETE CASCADE,
    key_prefix VARCHAR(24) NOT NULL,
    key_hash CHAR(64) NOT NULL UNIQUE,
    label VARCHAR(128),
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_tenant_api_keys_prefix ON tenant_api_keys (key_prefix);
CREATE INDEX idx_tenant_api_keys_tenant ON tenant_api_keys (tenant_id);

CREATE TABLE end_users (
    user_id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(tenant_id) ON DELETE CASCADE,
    external_user_id VARCHAR(128) NOT NULL,
    display_label VARCHAR(128),
    default_timezone VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_end_users_tenant_external UNIQUE (tenant_id, external_user_id)
);

CREATE INDEX idx_end_users_tenant_created ON end_users (tenant_id, created_at DESC);

CREATE TABLE catalog_items (
    item_id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(tenant_id) ON DELETE CASCADE,
    external_item_id VARCHAR(128),
    name VARCHAR(200) NOT NULL,
    subtitle VARCHAR(256),
    category VARCHAR(64),
    location GEOGRAPHY(Point, 4326),
    attributes JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_catalog_items_tenant_external UNIQUE (tenant_id, external_item_id)
);

CREATE INDEX idx_catalog_items_location_gist ON catalog_items USING GIST (location);
CREATE INDEX idx_catalog_items_tenant_category ON catalog_items (tenant_id, category);

CREATE TABLE behavioral_events (
    event_id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(tenant_id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES end_users(user_id) ON DELETE CASCADE,
    external_user_id VARCHAR(128) NOT NULL,
    idempotency_key VARCHAR(128),
    event_type VARCHAR(32) NOT NULL,
    item_id UUID NOT NULL REFERENCES catalog_items(item_id) ON DELETE CASCADE,
    occurred_at TIMESTAMPTZ NOT NULL,
    timezone VARCHAR(64),
    utc_offset_minutes INT,
    origin GEOGRAPHY(Point, 4326),
    channel VARCHAR(64),
    extra JSONB NOT NULL DEFAULT '{}'::jsonb,
    weight DOUBLE PRECISION NOT NULL DEFAULT 1.0 CHECK (weight > 0.0 AND weight <= 100.0),
    accepted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_behavioral_events_tenant_idempotency UNIQUE (tenant_id, idempotency_key)
);

CREATE INDEX idx_behavioral_events_tenant_user_time
    ON behavioral_events (tenant_id, user_id, occurred_at DESC);

CREATE TABLE user_cluster_profiles (
    profile_id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(tenant_id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES end_users(user_id) ON DELETE CASCADE,
    model_version VARCHAR(64) NOT NULL,
    clusters_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_user_cluster_profiles_tenant_user UNIQUE (tenant_id, user_id)
);

CREATE TABLE feedback_events (
    feedback_id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(tenant_id) ON DELETE CASCADE,
    recommendation_id UUID NOT NULL,
    user_id UUID NOT NULL REFERENCES end_users(user_id) ON DELETE CASCADE,
    external_user_id VARCHAR(128) NOT NULL,
    item_id UUID,
    rank_position INT,
    outcome VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_feedback_events_tenant_rec
    ON feedback_events (tenant_id, recommendation_id);
