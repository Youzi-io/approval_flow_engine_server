package com.youzi.afe.engine.spi;

import com.youzi.afe.mysql.domain.ProcessNotificationOutbox;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(ApprovalFlowNotificationChannel.class)
public class NoopApprovalFlowNotificationChannel implements ApprovalFlowNotificationChannel {
    @Override
    public boolean send(ProcessNotificationOutbox notification) {
        return true;
    }
}
