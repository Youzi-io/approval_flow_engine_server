package com.youzi.afe.engine.spi;

import com.youzi.afe.mysql.domain.ProcessTask;

public interface ApprovalFlowNotificationSender {
    void sendTaskUrged(ProcessTask task, String operator, String message);
}
