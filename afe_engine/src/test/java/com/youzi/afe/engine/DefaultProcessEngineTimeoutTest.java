package com.youzi.afe.engine;

import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.engine.enums.InstanceStatus;
import com.youzi.afe.engine.model.TimeoutHandleRequest;
import com.youzi.afe.engine.service.NodeResolver;
import com.youzi.afe.engine.service.ProcessHistory;
import com.youzi.afe.engine.service.TaskManager;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.mapper.ProcessDefinitionMapper;
import com.youzi.afe.mysql.mapper.ProcessExecutionMapper;
import com.youzi.afe.mysql.mapper.ProcessInstanceMapper;
import com.youzi.afe.mysql.mapper.ProcessNodeMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DefaultProcessEngineTimeoutTest {
    @Test
    void shouldMoveProcessForwardWhenExpiredTaskIsAutoCompleted() {
        ProcessDefinitionMapper definitionMapper = mock(ProcessDefinitionMapper.class);
        ProcessInstanceMapper instanceMapper = mock(ProcessInstanceMapper.class);
        ProcessNodeMapper nodeMapper = mock(ProcessNodeMapper.class);
        ProcessExecutionMapper executionMapper = mock(ProcessExecutionMapper.class);
        NodeResolver nodeResolver = mock(NodeResolver.class);
        TaskManager taskManager = mock(TaskManager.class);
        ProcessHistory processHistory = mock(ProcessHistory.class);
        JsonSupport jsonSupport = new JsonSupport();
        DefaultProcessEngine engine = new DefaultProcessEngine(definitionMapper, instanceMapper, nodeMapper,
                executionMapper, nodeResolver, taskManager, processHistory, jsonSupport, List.of(), List.of());
        ProcessTask expiredTask = task(1L, 2L, 10L);
        ProcessTask nextTask = task(3L, 2L, 11L);
        ProcessInstance instance = instance(2L);
        ProcessNode currentNode = node(10L);
        ProcessNode nextNode = node(11L);
        TimeoutHandleRequest request = new TimeoutHandleRequest();
        request.setAction("complete");
        request.setOperator("system");
        request.setComment("timeout");

        when(taskManager.findExpiredPendingTasks(any())).thenReturn(List.of(expiredTask));
        when(instanceMapper.selectById(2L)).thenReturn(instance);
        when(taskManager.completeTaskBySystem(expiredTask, "system", "timeout")).thenReturn(expiredTask);
        when(taskManager.checkMultiInstanceCompletion(expiredTask)).thenReturn(true);
        when(nodeMapper.selectById(10L)).thenReturn(currentNode);
        when(nodeResolver.resolveNextNodes(eq(currentNode), any())).thenReturn(List.of(nextNode));
        when(taskManager.createTasksForNode(eq(instance), eq(nextNode), any())).thenReturn(List.of(nextTask));
        when(instanceMapper.updateById(instance)).thenReturn(1);

        int handled = engine.handleTimeoutTasks(request);

        assertThat(handled).isEqualTo(1);
        assertThat(instance.getCurrentNodeIds()).isEqualTo("[11]");
        verify(taskManager).createTasksForNode(eq(instance), eq(nextNode), any());
        verify(processHistory).record(instance, expiredTask, ExecutionAction.TIMEOUT_COMPLETE, "system", 10L, 11L,
                "timeout");
    }

    private ProcessTask task(Long id, Long instanceId, Long nodeId) {
        ProcessTask task = new ProcessTask();
        task.setId(id);
        task.setTenantId("tenant_a");
        task.setInstanceId(instanceId);
        task.setNodeId(nodeId);
        return task;
    }

    private ProcessInstance instance(Long id) {
        ProcessInstance instance = new ProcessInstance();
        instance.setId(id);
        instance.setStatus(InstanceStatus.RUNNING.value());
        instance.setVariables("{}");
        return instance;
    }

    private ProcessNode node(Long id) {
        ProcessNode node = new ProcessNode();
        node.setId(id);
        return node;
    }
}
