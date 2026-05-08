package com.youzi.afe.engine.spi;

import com.youzi.afe.mysql.domain.ProcessWebhookOutbox;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(ApprovalFlowWebhookClient.class)
public class NoopApprovalFlowWebhookClient implements ApprovalFlowWebhookClient {
    @Override
    public boolean publish(ProcessWebhookOutbox webhook) {
        return true;
    }
}
