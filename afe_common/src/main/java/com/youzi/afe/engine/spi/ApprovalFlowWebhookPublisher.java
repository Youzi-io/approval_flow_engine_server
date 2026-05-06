package com.youzi.afe.engine.spi;

import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;

public interface ApprovalFlowWebhookPublisher {
    void publish(ExecutionAction action, ProcessInstance instance, ProcessTask task, String operator, String comment);
}
