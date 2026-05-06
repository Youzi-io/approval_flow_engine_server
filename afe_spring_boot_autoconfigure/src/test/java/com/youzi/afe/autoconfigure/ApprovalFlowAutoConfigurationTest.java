package com.youzi.afe.autoconfigure;

import com.youzi.afe.engine.ProcessEngine;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalFlowAutoConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ApprovalFlowAutoConfiguration.class));

    @Test
    void backsOffWhenApprovalFlowIsDisabled() {
        contextRunner.withPropertyValues("afe.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(ProcessEngine.class));
    }
}
