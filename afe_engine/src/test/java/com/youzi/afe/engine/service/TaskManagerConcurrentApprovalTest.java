package com.youzi.afe.engine.service;

import com.youzi.afe.engine.approver.ApproverResolverRegistry;
import com.youzi.afe.engine.enums.TaskStatus;
import com.youzi.afe.engine.enums.TaskType;
import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.mapper.ProcessNodeMapper;
import com.youzi.afe.mysql.mapper.ProcessTaskMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TaskManagerConcurrentApprovalTest {
    @Test
    void shouldAllowOnlyOneConcurrentApprovalToWinOptimisticUpdate() throws Exception {
        ProcessTaskMapper taskMapper = mock(ProcessTaskMapper.class);
        ProcessNodeMapper nodeMapper = mock(ProcessNodeMapper.class);
        ApproverResolverRegistry registry = mock(ApproverResolverRegistry.class);
        JsonSupport jsonSupport = new JsonSupport();
        ApprovalFlowDataPermissionManager permissionManager = new ApprovalFlowDataPermissionManager(List.of());
        TaskManager taskManager = new TaskManager(taskMapper, nodeMapper, registry, jsonSupport, permissionManager);
        AtomicBoolean updated = new AtomicBoolean(false);

        when(taskMapper.selectById(1L)).thenAnswer(invocation -> pendingTask(jsonSupport));
        when(taskMapper.updateById(org.mockito.ArgumentMatchers.any(ProcessTask.class)))
                .thenAnswer(invocation -> updated.compareAndSet(false, true) ? 1 : 0);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        Future<Object> first = executor.submit(() -> complete(taskManager, start));
        Future<Object> second = executor.submit(() -> complete(taskManager, start));
        start.countDown();

        List<Object> results = List.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS));
        executor.shutdownNow();

        assertThat(results.stream().filter(ProcessTask.class::isInstance).count()).isEqualTo(1L);
        assertThat(results.stream().filter(ProcessEngineException.class::isInstance).count()).isEqualTo(1L);
    }

    private Object complete(TaskManager taskManager, CountDownLatch start) throws InterruptedException {
        start.await();
        try {
            return taskManager.completeTask(1L, "user_001", "ok");
        } catch (ProcessEngineException e) {
            return e;
        }
    }

    private ProcessTask pendingTask(JsonSupport jsonSupport) {
        ProcessTask task = new ProcessTask();
        task.setId(1L);
        task.setInstanceId(1L);
        task.setNodeId(2L);
        task.setTaskType(TaskType.NORMAL.value());
        task.setAssignee("user_001");
        task.setAssigneeList(jsonSupport.toJson(List.of("user_001")));
        task.setStatus(TaskStatus.PENDING.value());
        task.setVersion(0);
        return task;
    }
}
