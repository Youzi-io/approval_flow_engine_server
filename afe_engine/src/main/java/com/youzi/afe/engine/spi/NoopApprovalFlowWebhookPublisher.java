package com.youzi.afe.engine.spi;

import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(ApprovalFlowWebhookPublisher.class)
public class NoopApprovalFlowWebhookPublisher implements ApprovalFlowWebhookPublisher {
    @Override
    public void publish(ExecutionAction action, ProcessInstance instance, ProcessTask task, String operator,
                        String comment) {
        // Default no-op. Business systems can provide their own webhook publisher bean.
    }
}
