CREATE TABLE IF NOT EXISTS tenant_profiles (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL DEFAULT '${tenantSchema}'
        CHECK (tenant_schema = '${tenantSchema}'),
    slug VARCHAR(45) NOT NULL,
    business_name VARCHAR(150) NOT NULL,
    ruc VARCHAR(11) NOT NULL,
    plan VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL DEFAULT '${tenantSchema}'
        CHECK (tenant_schema = '${tenantSchema}'),
    email VARCHAR(160) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(120) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    privacy_consent_accepted_at TIMESTAMPTZ NOT NULL,
    privacy_policy_version VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_devices (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL DEFAULT '${tenantSchema}'
        CHECK (tenant_schema = '${tenantSchema}'),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_type VARCHAR(30) NOT NULL,
    device_fingerprint VARCHAR(128) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_user_device_fingerprint UNIQUE (user_id, device_fingerprint)
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL DEFAULT '${tenantSchema}'
        CHECK (tenant_schema = '${tenantSchema}'),
    actor_user_id UUID,
    actor_role VARCHAR(20),
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(60) NOT NULL,
    resource_id VARCHAR(120),
    device_id VARCHAR(128),
    ip_address VARCHAR(64),
    user_agent VARCHAR(255),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_occurred_at ON audit_logs (occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_logs_action ON audit_logs (action);

ALTER TABLE tenant_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE tenant_profiles FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_profiles_isolation ON tenant_profiles
    USING (tenant_schema = current_setting('app.current_tenant', true))
    WITH CHECK (tenant_schema = current_setting('app.current_tenant', true));

ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE users FORCE ROW LEVEL SECURITY;
CREATE POLICY users_isolation ON users
    USING (tenant_schema = current_setting('app.current_tenant', true))
    WITH CHECK (tenant_schema = current_setting('app.current_tenant', true));

ALTER TABLE user_devices ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_devices FORCE ROW LEVEL SECURITY;
CREATE POLICY user_devices_isolation ON user_devices
    USING (tenant_schema = current_setting('app.current_tenant', true))
    WITH CHECK (tenant_schema = current_setting('app.current_tenant', true));

ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs FORCE ROW LEVEL SECURITY;
CREATE POLICY audit_logs_isolation ON audit_logs
    USING (tenant_schema = current_setting('app.current_tenant', true))
    WITH CHECK (tenant_schema = current_setting('app.current_tenant', true));

CREATE OR REPLACE FUNCTION "${tenantSchema}".prevent_audit_log_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_logs is immutable and cannot be updated or deleted';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_audit_logs_immutable ON audit_logs;
CREATE TRIGGER trg_audit_logs_immutable
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW EXECUTE FUNCTION "${tenantSchema}".prevent_audit_log_mutation();
