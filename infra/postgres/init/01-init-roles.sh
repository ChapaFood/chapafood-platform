#!/bin/sh
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    CREATE SCHEMA IF NOT EXISTS master;

    DO \$\$
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '${DB_APP_USER:-restosuite_app}') THEN
            EXECUTE format(
                'CREATE ROLE %I LOGIN PASSWORD %L NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS',
                '${DB_APP_USER:-restosuite_app}',
                '${DB_APP_PASSWORD}'
            );
        END IF;
    END
    \$\$;

    GRANT USAGE, CREATE ON SCHEMA master TO "${DB_APP_USER:-restosuite_app}";
    GRANT CREATE ON DATABASE "$POSTGRES_DB" TO "${DB_APP_USER:-restosuite_app}";
EOSQL
