CREATE TABLE IF NOT EXISTS auth_directory (
    id UUID PRIMARY KEY,
    email VARCHAR(160) NOT NULL UNIQUE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    tenant_slug VARCHAR(45) NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL,
    user_id UUID NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_master_auth_dir_tenant ON auth_directory (tenant_id);

CREATE TABLE IF NOT EXISTS auth_challenges (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    tenant_slug VARCHAR(45) NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL,
    user_id UUID NOT NULL,
    email VARCHAR(160) NOT NULL,
    code_hash VARCHAR(128) NOT NULL,
    device_type VARCHAR(30) NOT NULL,
    device_fingerprint VARCHAR(128),
    attempts INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 5,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_auth_challenges_user ON auth_challenges (user_id, consumed_at);
CREATE INDEX IF NOT EXISTS idx_auth_challenges_expires ON auth_challenges (expires_at);
