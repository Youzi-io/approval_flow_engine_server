package com.youzi.afe.engine.service;

import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.mysql.domain.ProcessExecution;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.mapper.ProcessExecutionMapper;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class ProcessHistory {
    private final ProcessExecutionMapper executionMapper;

    public ProcessHistory(ProcessExecutionMapper executionMapper) {
        this.executionMapper = executionMapper;
    }

    public void record(ProcessInstance instance, ProcessTask task, ExecutionAction action, String operator,
                       Long fromNodeId, Long toNodeId, String comment) {
        ProcessExecution execution = new ProcessExecution();
        execution.setInstanceId(instance.getId());
        execution.setTaskId(task == null ? null : task.getId());
        execution.setAction(action.value());
        execution.setOperator(operator);
        execution.setFromNodeId(fromNodeId);
        execution.setToNodeId(toNodeId);
        execution.setComment(comment);
        execution.setVariablesSnapshot(instance.getVariables());
        execution.setCreateTime(new Date());
        executionMapper.insert(execution);
    }
}
