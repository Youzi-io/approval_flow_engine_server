package com.youzi.afe.engine.outbox;

import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.engine.spi.ApprovalFlowWebhookPublisher;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "afe.outbox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxApprovalFlowWebhookPublisher implements ApprovalFlowWebhookPublisher {
    private final ApprovalFlowOutboxService outboxService;

    public OutboxApprovalFlowWebhookPublisher(ApprovalFlowOutboxService outboxService) {
        this.outboxService = outboxService;
    }

    @Override
    public void publish(ExecutionAction action, ProcessInstance instance, ProcessTask task, String operator,
                        String comment) {
        outboxService.enqueueWebhook(action, instance, task, operator, comment);
    }
}
