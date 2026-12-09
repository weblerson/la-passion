-- Idempotent bootstrap for La Passion 2.0 multi-vertical demo tenants & SHA-256 API keys
INSERT INTO tenants (tenant_id, slug, name, vertical, status, retention_days)
VALUES
    ('11111111-1111-4111-8111-111111111111', 'demo-mobility', 'La Passion Mobility Showcase', 'MOBILITY', 'ACTIVE', 365),
    ('22222222-2222-4222-8222-222222222222', 'demo-delivery', 'La Passion Food Delivery Showcase', 'FOOD_DELIVERY', 'ACTIVE', 365),
    ('33333333-3333-4333-8333-333333333333', 'demo-wellness', 'La Passion Wellness Showcase', 'HEALTHCARE', 'ACTIVE', 365)
ON CONFLICT (slug) DO NOTHING;

INSERT INTO tenant_api_keys (key_id, tenant_id, key_prefix, key_hash, label, status)
VALUES
    ('aaaa1111-1111-4111-8111-111111111111', '11111111-1111-4111-8111-111111111111', 'lp_demo_mob', '51fcc076a45a2f30d90f43a0dbba445db41f2d87042dce7ba5fab874def9784c', 'demo-mobility-key', 'ACTIVE'),
    ('aaaa2222-2222-4222-8222-222222222222', '22222222-2222-4222-8222-222222222222', 'lp_demo_del', '7705b89a442715eab6d026336328952ae75445e17ecd2e52b25ac058c9c00022', 'demo-delivery-key', 'ACTIVE'),
    ('aaaa3333-3333-4333-8333-333333333333', '33333333-3333-4333-8333-333333333333', 'lp_demo_wel', 'bf79efe0f21817e0be6789eb17ef6db4045e4eaa2b3b4fcb28fd521bc35a8bc3', 'demo-wellness-key', 'ACTIVE')
ON CONFLICT (key_hash) DO NOTHING;
