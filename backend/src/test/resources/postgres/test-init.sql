CREATE SCHEMA IF NOT EXISTS master;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'restosuite_app') THEN
        CREATE ROLE restosuite_app LOGIN PASSWORD 'restosuite_test_password'
            NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS;
    END IF;
END
$$;

GRANT USAGE, CREATE ON SCHEMA master TO restosuite_app;
GRANT CREATE ON DATABASE restosuite TO restosuite_app;
