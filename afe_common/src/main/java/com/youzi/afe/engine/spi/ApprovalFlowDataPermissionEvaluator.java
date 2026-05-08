package com.youzi.afe.engine.spi;

import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;

public interface ApprovalFlowDataPermissionEvaluator {
    default boolean canReadInstance(String operator, ProcessInstance instance) {
        return true;
    }

    default boolean canReadTask(String operator, ProcessTask task) {
        return true;
    }

    default boolean canOperateTask(String operator, ProcessTask task) {
        return operator != null && operator.equals(task.getAssignee());
    }
}
