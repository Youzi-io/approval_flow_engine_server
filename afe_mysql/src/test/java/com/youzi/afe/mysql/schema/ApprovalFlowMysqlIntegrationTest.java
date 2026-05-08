package com.youzi.afe.mysql.schema;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalFlowMysqlIntegrationTest {
    @Test
    void shouldCreateSchemaAndStoreTenantScopedDefinitionsWhenMysqlIsProvided() {
        String url = System.getProperty("afe.integration.mysql.url");
        Assumptions.assumeTrue(Boolean.getBoolean("afe.integration.mysql.enabled") && hasText(url),
                "Set -Dafe.integration.mysql.enabled=true and -Dafe.integration.mysql.url=jdbc:mysql://...");

        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("com.mysql.cj.jdbc.Driver");
        dataSource.setUrl(url);
        dataSource.setUsername(System.getProperty("afe.integration.mysql.username", "root"));
        dataSource.setPassword(System.getProperty("afe.integration.mysql.password", "root"));

        ResourceDatabasePopulator populator =
                new ResourceDatabasePopulator(new ClassPathResource("sql/approval_flow_schema.sql"));
        populator.execute(dataSource);

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        String code = "it_" + UUID.randomUUID().toString().replace("-", "");
        jdbcTemplate.update("""
                insert into process_definition
                    (tenant_id, code, name, version, status, created_at)
                values
                    (?, ?, ?, ?, ?, now()),
                    (?, ?, ?, ?, ?, now())
                """, "tenant_a", code, "Tenant A", 1, 1, "tenant_b", code, "Tenant B", 1, 1);

        Integer tenantACount = jdbcTemplate.queryForObject("""
                select count(*) from process_definition where tenant_id = ? and code = ?
                """, Integer.class, "tenant_a", code);
        Integer tenantBCount = jdbcTemplate.queryForObject("""
                select count(*) from process_definition where tenant_id = ? and code = ?
                """, Integer.class, "tenant_b", code);

        assertThat(tenantACount).isEqualTo(1);
        assertThat(tenantBCount).isEqualTo(1);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
