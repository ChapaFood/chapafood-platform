package com.restosuite.shared.persistence;

import com.restosuite.shared.tenancy.SchemaNameValidator;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.stereotype.Component;

@Component
public class SchemaMultiTenantConnectionProvider implements MultiTenantConnectionProvider<String> {

    private final DataSource dataSource;

    public SchemaMultiTenantConnectionProvider(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        return getConnection(SchemaNameValidator.MASTER_SCHEMA);
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        releaseConnection(SchemaNameValidator.MASTER_SCHEMA, connection);
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        String safeSchema = SchemaNameValidator.requireValidSchema(tenantIdentifier);
        Connection connection = dataSource.getConnection();
        try {
            applyTenantSessionState(connection, safeSchema);
            return connection;
        } catch (SQLException ex) {
            connection.close();
            throw ex;
        }
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        try (connection) {
            applyTenantSessionState(connection, SchemaNameValidator.MASTER_SCHEMA);
            try (PreparedStatement stmt = connection.prepareStatement(
                    "SELECT set_config('app.current_tenant', '', false)")) {
                stmt.execute();
            }
        }
    }

    private void applyTenantSessionState(Connection connection, String safeSchema) throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("SET search_path TO \"" + safeSchema + "\"");
        }
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT set_config('app.current_tenant', ?, false)")) {
            stmt.setString(1, safeSchema);
            stmt.execute();
        }
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return unwrapType.isAssignableFrom(getClass()) || unwrapType.isAssignableFrom(DataSource.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T unwrap(Class<T> unwrapType) {
        if (unwrapType.isAssignableFrom(getClass())) {
            return (T) this;
        }
        if (unwrapType.isAssignableFrom(DataSource.class)) {
            return (T) dataSource;
        }
        throw new IllegalArgumentException("Cannot unwrap to " + unwrapType.getName());
    }
}
