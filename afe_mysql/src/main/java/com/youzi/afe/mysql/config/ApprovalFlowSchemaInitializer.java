package com.youzi.afe.mysql.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ApprovalFlowSchemaInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ApprovalFlowSchemaInitializer.class);
    private static final String SCHEMA_LOCATION = "sql/approval_flow_schema.sql";
    private static final List<String> REQUIRED_TABLES = List.of(
            "process_definition",
            "process_node",
            "process_instance",
            "process_task",
            "process_execution",
            "process_audit_log",
            "process_notification_outbox",
            "process_webhook_outbox"
    );
    private static final Map<String, String> REQUIRED_COLUMNS = Map.of(
            "process_definition.tenant_id",
            "alter table process_definition add column tenant_id varchar(64) not null default 'default' after id",
            "process_node.tenant_id",
            "alter table process_node add column tenant_id varchar(64) not null default 'default' after id",
            "process_instance.tenant_id",
            "alter table process_instance add column tenant_id varchar(64) not null default 'default' after id",
            "process_task.tenant_id",
            "alter table process_task add column tenant_id varchar(64) not null default 'default' after id",
            "process_execution.tenant_id",
            "alter table process_execution add column tenant_id varchar(64) not null default 'default' after id"
    );

    private final DataSource dataSource;
    private final Environment environment;
    private final boolean autoInit;

    public ApprovalFlowSchemaInitializer(DataSource dataSource,
                                         Environment environment,
                                         @Value("${afe.schema.auto-init:false}") boolean autoInit) {
        this.dataSource = dataSource;
        this.environment = environment;
        this.autoInit = autoInit;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (environment.acceptsProfiles(Profiles.of("pro"))) {
            log.info("Approval flow schema auto initialization is skipped in pro profile");
            return;
        }
        if (!environment.acceptsProfiles(Profiles.of("dev"))) {
            log.info("Approval flow schema auto initialization only runs in dev profile");
            return;
        }
        if (!autoInit) {
            log.info("Approval flow schema auto initialization is disabled");
            return;
        }
        List<String> missingTables = missingTables();
        if (missingTables.isEmpty()) {
            log.info("Approval flow schema tables already exist");
        } else {
            log.info("Missing approval flow schema tables in dev profile: {}", missingTables);
            initializeSchema();
        }
        List<String> missingColumns = missingColumns();
        if (!missingColumns.isEmpty()) {
            initializeMissingColumns(missingColumns);
        }
    }

    private void initializeSchema() {
        ClassPathResource schema = new ClassPathResource(SCHEMA_LOCATION);
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(schema);
        populator.setSqlScriptEncoding("UTF-8");
        populator.setContinueOnError(false);
        populator.execute(dataSource);
        log.info("Approval flow schema initialized from classpath:{}", SCHEMA_LOCATION);
    }

    private List<String> missingTables() {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String catalog = connection.getCatalog();
            String schema = connection.getSchema();
            List<String> missingTables = new ArrayList<>();
            for (String tableName : REQUIRED_TABLES) {
                if (!tableExists(metaData, catalog, schema, tableName)) {
                    missingTables.add(tableName);
                }
            }
            return missingTables;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to inspect approval flow schema tables", e);
        }
    }

    private List<String> missingColumns() {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String catalog = connection.getCatalog();
            String schema = connection.getSchema();
            List<String> missingColumns = new ArrayList<>();
            for (String tableColumn : REQUIRED_COLUMNS.keySet()) {
                String[] parts = tableColumn.split("\\.");
                if (!columnExists(metaData, catalog, schema, parts[0], parts[1])) {
                    missingColumns.add(tableColumn);
                }
            }
            return missingColumns;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to inspect approval flow schema columns", e);
        }
    }

    private boolean columnExists(DatabaseMetaData metaData, String catalog, String schema, String tableName,
                                 String columnName) throws SQLException {
        try (ResultSet columns = metaData.getColumns(catalog, schema, tableName, columnName)) {
            while (columns.next()) {
                if (columnName.equalsIgnoreCase(columns.getString("COLUMN_NAME"))) {
                    return true;
                }
            }
        }
        return schema != null && columnExists(metaData, catalog, null, tableName, columnName);
    }

    private void initializeMissingColumns(List<String> missingColumns) {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        for (String missingColumn : missingColumns) {
            String sql = REQUIRED_COLUMNS.get(missingColumn);
            log.info("Adding missing approval flow schema column: {}", missingColumn);
            jdbcTemplate.execute(sql);
        }
    }

    private boolean tableExists(DatabaseMetaData metaData, String catalog, String schema, String tableName)
            throws SQLException {
        Set<String> tablePatterns = new LinkedHashSet<>();
        tablePatterns.add(tableName);
        tablePatterns.add(tableName.toUpperCase());
        tablePatterns.add(tableName.toLowerCase());
        if (tableExists(metaData, catalog, schema, tableName, tablePatterns)) {
            return true;
        }
        return schema != null && tableExists(metaData, catalog, null, tableName, tablePatterns);
    }

    private boolean tableExists(DatabaseMetaData metaData, String catalog, String schema, String tableName,
                                Set<String> tablePatterns) throws SQLException {
        for (String tablePattern : tablePatterns) {
            try (ResultSet tables = metaData.getTables(catalog, schema, tablePattern, new String[]{"TABLE"})) {
                while (tables.next()) {
                    if (tableName.equalsIgnoreCase(tables.getString("TABLE_NAME"))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
