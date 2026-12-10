-- Ensure RLS permits migration updates and initial seeding inside this tenant schema
SELECT set_config('app.current_tenant', '${tenantSchema}', true);

CREATE TABLE IF NOT EXISTS roles (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL DEFAULT '${tenantSchema}'
        CHECK (tenant_schema = '${tenantSchema}'),
    code VARCHAR(40) NOT NULL UNIQUE,
    display_name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    administrative BOOLEAN NOT NULL DEFAULT FALSE,
    system_role BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS role_permissions (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_code VARCHAR(60) NOT NULL,
    tenant_id UUID NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL DEFAULT '${tenantSchema}'
        CHECK (tenant_schema = '${tenantSchema}'),
    PRIMARY KEY (role_id, permission_code)
);

ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles FORCE ROW LEVEL SECURITY;
CREATE POLICY roles_isolation ON roles
    USING (tenant_schema = current_setting('app.current_tenant', true))
    WITH CHECK (tenant_schema = current_setting('app.current_tenant', true));

ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions FORCE ROW LEVEL SECURITY;
CREATE POLICY role_permissions_isolation ON role_permissions
    USING (tenant_schema = current_setting('app.current_tenant', true))
    WITH CHECK (tenant_schema = current_setting('app.current_tenant', true));

INSERT INTO roles (id, tenant_id, tenant_schema, code, display_name, description, administrative, system_role, active)
VALUES
    ('00000000-0000-4000-8000-000000000001', '${tenantId}'::uuid, '${tenantSchema}', 'GERENTE', 'Gerente', 'Control total del restaurante, aprobaciones, usuarios, roles y auditoría', TRUE, TRUE, TRUE),
    ('00000000-0000-4000-8000-000000000002', '${tenantId}'::uuid, '${tenantSchema}', 'ADMINISTRADOR', 'Administrador', 'Gestión operativa diaria, usuarios operativos, inventario y aprobaciones', TRUE, TRUE, TRUE),
    ('00000000-0000-4000-8000-000000000003', '${tenantId}'::uuid, '${tenantSchema}', 'CAJERO', 'Cajero', 'Operación de caja, cobros y emisión de comprobantes', FALSE, TRUE, TRUE),
    ('00000000-0000-4000-8000-000000000004', '${tenantId}'::uuid, '${tenantSchema}', 'MOZO', 'Mozo', 'Toma de pedidos en salón y solicitudes de excepción', FALSE, TRUE, TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_code, tenant_id, tenant_schema)
VALUES
    -- GERENTE (full access)
    ('00000000-0000-4000-8000-000000000001', 'TENANT_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'USERS_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'USERS_MANAGE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'ROLES_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'ROLES_MANAGE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'DEVICES_MANAGE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'AUDIT_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'APPROVALS_DECIDE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'REPORTS_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'POS_OPERATE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'INVOICING_EMIT', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'ORDERS_TAKE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000001', 'INVENTORY_MANAGE', '${tenantId}'::uuid, '${tenantSchema}'),

    -- ADMINISTRADOR
    ('00000000-0000-4000-8000-000000000002', 'TENANT_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'USERS_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'USERS_MANAGE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'ROLES_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'DEVICES_MANAGE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'AUDIT_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'APPROVALS_DECIDE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'REPORTS_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'POS_OPERATE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'INVOICING_EMIT', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'ORDERS_TAKE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000002', 'INVENTORY_MANAGE', '${tenantId}'::uuid, '${tenantSchema}'),

    -- CAJERO
    ('00000000-0000-4000-8000-000000000003', 'TENANT_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000003', 'POS_OPERATE', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000003', 'INVOICING_EMIT', '${tenantId}'::uuid, '${tenantSchema}'),

    -- MOZO
    ('00000000-0000-4000-8000-000000000004', 'TENANT_READ', '${tenantId}'::uuid, '${tenantSchema}'),
    ('00000000-0000-4000-8000-000000000004', 'ORDERS_TAKE', '${tenantId}'::uuid, '${tenantSchema}')
ON CONFLICT (role_id, permission_code) DO NOTHING;

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS role_id UUID REFERENCES roles(id),
    ADD COLUMN IF NOT EXISTS token_version BIGINT NOT NULL DEFAULT 1;

ALTER TABLE users ALTER COLUMN role TYPE VARCHAR(40);
ALTER TABLE audit_logs ALTER COLUMN actor_role TYPE VARCHAR(40);

UPDATE users
SET role = CASE role
    WHEN 'OWNER' THEN 'GERENTE'
    WHEN 'MANAGER' THEN 'ADMINISTRADOR'
    WHEN 'CASHIER' THEN 'CAJERO'
    WHEN 'WAITER' THEN 'MOZO'
    ELSE role
END
WHERE role IN ('OWNER', 'MANAGER', 'CASHIER', 'WAITER');

UPDATE users u
SET role_id = r.id
FROM roles r
WHERE r.code = u.role
  AND u.role_id IS NULL;

ALTER TABLE users ALTER COLUMN role_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_users_role_id ON users (role_id);
