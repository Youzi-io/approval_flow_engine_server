package com.youzi.afe.engine.service;

import com.youzi.afe.engine.context.ApprovalFlowContext;
import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.engine.spi.ApprovalFlowDataPermissionEvaluator;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ApprovalFlowDataPermissionManager {
    private final List<ApprovalFlowDataPermissionEvaluator> evaluators;

    public ApprovalFlowDataPermissionManager(List<ApprovalFlowDataPermissionEvaluator> evaluators) {
        this.evaluators = evaluators;
    }

    public boolean canReadInstance(ProcessInstance instance) {
        return canReadInstance(ApprovalFlowContext.getOperator(), instance);
    }

    public boolean canReadInstance(String operator, ProcessInstance instance) {
        if (instance == null || evaluators.isEmpty()) {
            return true;
        }
        return evaluators.stream().allMatch(evaluator -> evaluator.canReadInstance(operator, instance));
    }

    public boolean canReadTask(ProcessTask task) {
        return canReadTask(ApprovalFlowContext.getOperator(), task);
    }

    public boolean canReadTask(String operator, ProcessTask task) {
        if (task == null || evaluators.isEmpty()) {
            return true;
        }
        return evaluators.stream().allMatch(evaluator -> evaluator.canReadTask(operator, task));
    }

    public void assertCanReadInstance(ProcessInstance instance) {
        if (!canReadInstance(instance)) {
            throw new ProcessEngineException("No permission to read process instance: " + instance.getId());
        }
    }

    public void assertCanReadTask(ProcessTask task) {
        if (!canReadTask(task)) {
            throw new ProcessEngineException("No permission to read process task: " + task.getId());
        }
    }

    public void assertCanOperateTask(String operator, ProcessTask task) {
        if (task == null || evaluators.isEmpty()) {
            return;
        }
        boolean permitted = evaluators.stream().allMatch(evaluator -> evaluator.canOperateTask(operator, task));
        if (!permitted) {
            throw new ProcessEngineException("No permission to operate process task: " + task.getId());
        }
    }
}
