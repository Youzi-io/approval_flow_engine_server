package com.youzi.afe.autoconfigure;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.sql.DataSource;

@AutoConfiguration
@ConditionalOnClass(DataSource.class)
@ConditionalOnProperty(prefix = "afe", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(ApprovalFlowProperties.class)
@ComponentScan(basePackages = {
        "com.youzi.afe.engine",
        "com.youzi.afe.mysql.config"
})
@MapperScan("com.youzi.afe.mysql.mapper")
@EnableScheduling
public class ApprovalFlowAutoConfiguration {
}
