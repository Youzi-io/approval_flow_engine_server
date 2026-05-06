package com.youzi.afe.engine.spi;

import com.youzi.afe.mysql.domain.ProcessTask;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(ApprovalFlowNotificationSender.class)
public class NoopApprovalFlowNotificationSender implements ApprovalFlowNotificationSender {
    @Override
    public void sendTaskUrged(ProcessTask task, String operator, String message) {
        // Default no-op. Business systems can provide their own notification sender bean.
    }
}
