package com.youzi.afe.admin.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;

@AutoConfiguration
@ConditionalOnProperty(prefix = "afe.web", name = "enabled", havingValue = "true", matchIfMissing = true)
@ComponentScan(basePackages = "com.youzi.afe.admin")
public class ApprovalFlowWebAutoConfiguration {
}
