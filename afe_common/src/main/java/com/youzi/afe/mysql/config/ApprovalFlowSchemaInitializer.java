package com.youzi.afe.mysql.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class ApprovalFlowSchemaInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ApprovalFlowSchemaInitializer.class);
    private static final String SCHEMA_LOCATION = "sql/approval_flow_schema.sql";

    private final DataSource dataSource;
    private final boolean autoInit;

    public ApprovalFlowSchemaInitializer(DataSource dataSource,
                                         @Value("${afe.schema.auto-init:true}") boolean autoInit) {
        this.dataSource = dataSource;
        this.autoInit = autoInit;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!autoInit) {
            log.info("Approval flow schema auto initialization is disabled");
            return;
        }
        ClassPathResource schema = new ClassPathResource(SCHEMA_LOCATION);
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(schema);
        populator.setSqlScriptEncoding("UTF-8");
        populator.setContinueOnError(false);
        populator.execute(dataSource);
        log.info("Approval flow schema initialized from classpath:{}", SCHEMA_LOCATION);
    }
}
