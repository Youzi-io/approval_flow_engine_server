package com.youzi.afe.engine.outbox;

import com.youzi.afe.engine.spi.ApprovalFlowNotificationSender;
import com.youzi.afe.mysql.domain.ProcessTask;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "afe.outbox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxApprovalFlowNotificationSender implements ApprovalFlowNotificationSender {
    private final ApprovalFlowOutboxService outboxService;

    public OutboxApprovalFlowNotificationSender(ApprovalFlowOutboxService outboxService) {
        this.outboxService = outboxService;
    }

    @Override
    public void sendTaskUrged(ProcessTask task, String operator, String message) {
        outboxService.enqueueTaskUrged(task, operator, message);
    }
}
