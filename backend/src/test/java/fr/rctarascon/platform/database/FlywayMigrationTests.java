package fr.rctarascon.platform.database;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.DriverManager;
import java.util.HashMap;
import java.util.Set;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class FlywayMigrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("rct_platform")
            .withUsername("rct_test")
            .withPassword("rct_test");

    @Test
    void migrationsCreateOutboxAndAuditTables() throws Exception {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .load()
                .migrate();

        try (var connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                var statement = connection.prepareStatement("""
                        SELECT table_name
                        FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name IN ('outbox_event', 'audit_log')
                        """);
                var resultSet = statement.executeQuery()) {
            var tables = new java.util.HashSet<String>();
            while (resultSet.next()) {
                tables.add(resultSet.getString("table_name"));
            }
            assertThat(tables).isEqualTo(Set.of("outbox_event", "audit_log"));
        }

        try (var connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                var statement = connection.prepareStatement("""
                        SELECT table_name, column_name, data_type
                        FROM information_schema.columns
                        WHERE table_schema = 'public'
                          AND (table_name, column_name) IN (
                              ('outbox_event', 'id'),
                              ('outbox_event', 'payload'),
                              ('outbox_event', 'occurred_at'),
                              ('audit_log', 'id'),
                              ('audit_log', 'details'),
                              ('audit_log', 'occurred_at')
                          )
                        """);
                var resultSet = statement.executeQuery()) {
            var columnTypes = new HashMap<String, String>();
            while (resultSet.next()) {
                columnTypes.put(
                        resultSet.getString("table_name") + "." + resultSet.getString("column_name"),
                        resultSet.getString("data_type"));
            }
            assertThat(columnTypes)
                    .containsEntry("outbox_event.id", "uuid")
                    .containsEntry("outbox_event.payload", "jsonb")
                    .containsEntry("outbox_event.occurred_at", "timestamp with time zone")
                    .containsEntry("audit_log.id", "uuid")
                    .containsEntry("audit_log.details", "jsonb")
                    .containsEntry("audit_log.occurred_at", "timestamp with time zone");
        }

        try (var connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                var statement = connection.prepareStatement("""
                        SELECT indexname
                        FROM pg_indexes
                        WHERE schemaname = 'public'
                          AND indexname IN (
                              'idx_outbox_event_pending',
                              'idx_outbox_event_aggregate',
                              'idx_audit_log_resource',
                              'idx_audit_log_actor')
                        """);
                var resultSet = statement.executeQuery()) {
            var indexes = new java.util.HashSet<String>();
            while (resultSet.next()) {
                indexes.add(resultSet.getString("indexname"));
            }
            assertThat(indexes).containsExactlyInAnyOrder(
                    "idx_outbox_event_pending",
                    "idx_outbox_event_aggregate",
                    "idx_audit_log_resource",
                    "idx_audit_log_actor");
        }
    }
}
