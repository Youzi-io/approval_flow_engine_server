package com.youzi.afe.engine.spi;

import com.youzi.afe.mysql.domain.ProcessWebhookOutbox;

public interface ApprovalFlowWebhookClient {
    boolean publish(ProcessWebhookOutbox webhook);
}
