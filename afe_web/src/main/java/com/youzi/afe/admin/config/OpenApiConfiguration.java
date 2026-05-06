package com.youzi.afe.admin.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    public OpenAPI approvalFlowOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("审批流引擎接口文档")
                        .description("用于流程定义、流程节点、流程实例、审批任务和执行历史的 REST API。")
                        .version("v1")
                        .license(new License().name("Apache 2.0")));
    }
}
