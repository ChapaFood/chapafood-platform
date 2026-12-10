package com.restosuite.shared.persistence;

import com.restosuite.shared.tenancy.SchemaNameValidator;
import com.restosuite.shared.tenancy.TenantLookupPort;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class TenantFlywayMigrator {

    private static final Logger log = LoggerFactory.getLogger(TenantFlywayMigrator.class);

    private final DataSource dataSource;
    private final TenantLookupPort tenantLookupPort;

    public TenantFlywayMigrator(DataSource dataSource, TenantLookupPort tenantLookupPort) {
        this.dataSource = dataSource;
        this.tenantLookupPort = tenantLookupPort;
    }

    public void provisionAndMigrate(String schemaName) {
        String safeSchema = SchemaNameValidator.requireValidSchema(schemaName);
        if (SchemaNameValidator.MASTER_SCHEMA.equals(safeSchema)) {
            throw new IllegalArgumentException("Master schema cannot be provisioned as a tenant schema");
        }
        createSchemaIfNotExists(safeSchema);
        Flyway.configure()
                .dataSource(dataSource)
                .schemas(safeSchema)
                .defaultSchema(safeSchema)
                .locations("classpath:db/migration/tenant")
                .placeholders(Map.of("tenantSchema", safeSchema))
                .load()
                .migrate();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void migrateExistingActiveTenants() {
        List<String> schemas = tenantLookupPort.findAllActiveSchemas();
        for (String schema : schemas) {
            log.info("Synchronizing Flyway migrations for tenant schema {}", schema);
            provisionAndMigrate(schema);
        }
    }

    private void createSchemaIfNotExists(String safeSchema) {
        try (Connection connection = dataSource.getConnection();
                Statement stmt = connection.createStatement()) {
            stmt.execute("CREATE SCHEMA IF NOT EXISTS \"" + safeSchema + "\"");
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create PostgreSQL schema " + safeSchema, ex);
        }
    }
}
