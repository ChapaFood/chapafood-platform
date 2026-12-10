CREATE TABLE IF NOT EXISTS tenants (
    id UUID PRIMARY KEY,
    slug VARCHAR(45) NOT NULL UNIQUE,
    business_name VARCHAR(150) NOT NULL,
    ruc VARCHAR(11) NOT NULL UNIQUE,
    plan VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    schema_name VARCHAR(64) NOT NULL UNIQUE,
    privacy_policy_version VARCHAR(20) NOT NULL,
    privacy_consent_accepted_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_master_tenants_slug ON tenants (slug);
CREATE INDEX IF NOT EXISTS idx_master_tenants_status ON tenants (status);
