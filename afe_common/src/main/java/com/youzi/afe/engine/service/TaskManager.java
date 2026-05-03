package com.youzi.afe.engine.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.youzi.afe.engine.approver.ApproverResolverRegistry;
import com.youzi.afe.engine.enums.MultiInstanceType;
import com.youzi.afe.engine.enums.TaskStatus;
import com.youzi.afe.engine.enums.TaskType;
import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.mapper.ProcessNodeMapper;
import com.youzi.afe.mysql.mapper.ProcessTaskMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Component
public class TaskManager {
    private final ProcessTaskMapper taskMapper;
    private final ProcessNodeMapper nodeMapper;
    private final ApproverResolverRegistry approverResolverRegistry;
    private final JsonSupport jsonSupport;

    public TaskManager(ProcessTaskMapper taskMapper, ProcessNodeMapper nodeMapper,
                       ApproverResolverRegistry approverResolverRegistry, JsonSupport jsonSupport) {
        this.taskMapper = taskMapper;
        this.nodeMapper = nodeMapper;
        this.approverResolverRegistry = approverResolverRegistry;
        this.jsonSupport = jsonSupport;
    }

    public List<ProcessTask> createTasksForNode(ProcessInstance instance, ProcessNode node, Map<String, Object> variables) {
        List<String> approvers = approverResolverRegistry.get(node.getApproverType()).resolve(node, instance, variables);
        if (approvers.isEmpty()) {
            throw new ProcessEngineException("No approver resolved for node: " + node.getNodeCode());
        }
        if (MultiInstanceType.isMulti(node.getMultiInstance())) {
            return createMultiInstanceTasks(instance, node, approvers);
        }
        List<ProcessTask> tasks = new ArrayList<>();
        for (String approver : approvers) {
            ProcessTask task = baseTask(instance, node);
            task.setTaskType(TaskType.NORMAL.value());
            task.setAssignee(approver);
            task.setAssigneeList(jsonSupport.toJson(List.of(approver)));
            taskMapper.insert(task);
            tasks.add(task);
        }
        return tasks;
    }

    public ProcessTask completeTask(Long taskId, String operator, String comment) {
        ProcessTask task = requirePendingTask(taskId);
        assertAssignee(task, operator);
        task.setStatus(TaskStatus.APPROVED.value());
        task.setCompleteTime(new Date());
        task.setComment(comment);
        int updated = taskMapper.updateById(task);
        if (updated != 1) {
            throw new ProcessEngineException("Task was updated by another request: " + taskId);
        }
        return task;
    }

    public ProcessTask rejectTask(Long taskId, String operator, String comment) {
        ProcessTask task = requirePendingTask(taskId);
        assertAssignee(task, operator);
        task.setStatus(TaskStatus.REJECTED.value());
        task.setCompleteTime(new Date());
        task.setComment(comment);
        int updated = taskMapper.updateById(task);
        if (updated != 1) {
            throw new ProcessEngineException("Task was updated by another request: " + taskId);
        }
        return task;
    }

    public boolean checkMultiInstanceCompletion(ProcessTask childTask) {
        if (childTask.getParentTaskId() == null) {
            return true;
        }
        ProcessTask parent = taskMapper.selectById(childTask.getParentTaskId());
        if (parent == null) {
            throw new ProcessEngineException("Parent task not found: " + childTask.getParentTaskId());
        }
        List<ProcessTask> children = taskMapper.selectList(new LambdaQueryWrapper<ProcessTask>()
                .eq(ProcessTask::getParentTaskId, parent.getId())
                .orderByAsc(ProcessTask::getId));
        List<String> approvers = jsonSupport.toStringList(parent.getAssigneeList());
        ProcessNode node = nodeMapper.selectById(parent.getNodeId());
        if (node == null) {
            throw new ProcessEngineException("Process node not found: " + parent.getNodeId());
        }
        if (MultiInstanceType.OR.value().equals(node.getMultiInstance())) {
            cancelOtherPendingChildren(parent.getId(), childTask.getId());
            completeParent(parent);
            return true;
        }
        long approved = children.stream().filter(task -> TaskStatus.APPROVED.value().equals(task.getStatus())).count();
        if (MultiInstanceType.SEQUENTIAL.value().equals(node.getMultiInstance()) && approved < approvers.size()) {
            createSequentialChild(parent, approved, approvers);
            return false;
        }
        if (approved >= approvers.size()) {
            completeParent(parent);
            return true;
        }
        return false;
    }

    public List<ProcessTask> findPendingTasks(Long instanceId) {
        return taskMapper.selectList(new LambdaQueryWrapper<ProcessTask>()
                .eq(ProcessTask::getInstanceId, instanceId)
                .eq(ProcessTask::getStatus, TaskStatus.PENDING.value())
                .orderByAsc(ProcessTask::getId));
    }

    public void cancelPendingTasksAtNode(Long instanceId, Long nodeId) {
        taskMapper.update(null, new LambdaUpdateWrapper<ProcessTask>()
                .eq(ProcessTask::getInstanceId, instanceId)
                .eq(ProcessTask::getNodeId, nodeId)
                .eq(ProcessTask::getStatus, TaskStatus.PENDING.value())
                .set(ProcessTask::getStatus, TaskStatus.CANCELED.value())
                .set(ProcessTask::getCompleteTime, new Date()));
    }

    private List<ProcessTask> createMultiInstanceTasks(ProcessInstance instance, ProcessNode node, List<String> approvers) {
        ProcessTask parent = baseTask(instance, node);
        parent.setTaskType(TaskType.MULTI_PARENT.value());
        parent.setAssigneeList(jsonSupport.toJson(approvers));
        taskMapper.insert(parent);

        List<ProcessTask> tasks = new ArrayList<>();
        tasks.add(parent);
        if (MultiInstanceType.SEQUENTIAL.value().equals(node.getMultiInstance())) {
            ProcessTask child = childTask(parent, approvers.get(0));
            taskMapper.insert(child);
            tasks.add(child);
            return tasks;
        }
        for (String approver : approvers) {
            ProcessTask child = childTask(parent, approver);
            taskMapper.insert(child);
            tasks.add(child);
        }
        return tasks;
    }

    private ProcessTask baseTask(ProcessInstance instance, ProcessNode node) {
        ProcessTask task = new ProcessTask();
        task.setInstanceId(instance.getId());
        task.setNodeId(node.getId());
        task.setNodeName(node.getNodeName());
        task.setStatus(TaskStatus.PENDING.value());
        task.setExpireTime(expireTime(node.getTimeLimit()));
        task.setVersion(0);
        return task;
    }

    private ProcessTask childTask(ProcessTask parent, String approver) {
        ProcessTask child = new ProcessTask();
        child.setInstanceId(parent.getInstanceId());
        child.setNodeId(parent.getNodeId());
        child.setNodeName(parent.getNodeName());
        child.setTaskType(TaskType.NORMAL.value());
        child.setParentTaskId(parent.getId());
        child.setAssignee(approver);
        child.setAssigneeList(jsonSupport.toJson(List.of(approver)));
        child.setStatus(TaskStatus.PENDING.value());
        child.setExpireTime(parent.getExpireTime());
        child.setVersion(0);
        return child;
    }

    private void createSequentialChild(ProcessTask parent, long approvedCount, List<String> approvers) {
        String nextApprover = approvers.get((int) approvedCount);
        long existing = taskMapper.selectCount(new LambdaQueryWrapper<ProcessTask>()
                .eq(ProcessTask::getParentTaskId, parent.getId())
                .eq(ProcessTask::getAssignee, nextApprover));
        if (existing == 0) {
            taskMapper.insert(childTask(parent, nextApprover));
        }
    }

    private ProcessTask requirePendingTask(Long taskId) {
        ProcessTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new ProcessEngineException("Task not found: " + taskId);
        }
        if (!TaskStatus.PENDING.value().equals(task.getStatus())) {
            throw new ProcessEngineException("Task is not pending: " + taskId);
        }
        if (TaskType.MULTI_PARENT.value().equals(task.getTaskType())) {
            throw new ProcessEngineException("Multi-instance parent task cannot be completed directly: " + taskId);
        }
        return task;
    }

    private void assertAssignee(ProcessTask task, String operator) {
        if (operator == null || operator.isBlank()) {
            throw new ProcessEngineException("Operator is required");
        }
        if (operator.equals(task.getAssignee())) {
            return;
        }
        if (jsonSupport.toStringList(task.getAssigneeList()).contains(operator)) {
            return;
        }
        throw new ProcessEngineException("Operator is not task assignee: " + operator);
    }

    private void completeParent(ProcessTask parent) {
        parent.setStatus(TaskStatus.APPROVED.value());
        parent.setCompleteTime(new Date());
        int updated = taskMapper.updateById(parent);
        if (updated != 1) {
            throw new ProcessEngineException("Parent task was updated by another request: " + parent.getId());
        }
    }

    private void cancelOtherPendingChildren(Long parentTaskId, Long completedChildId) {
        taskMapper.update(null, new LambdaUpdateWrapper<ProcessTask>()
                .eq(ProcessTask::getParentTaskId, parentTaskId)
                .ne(ProcessTask::getId, completedChildId)
                .eq(ProcessTask::getStatus, TaskStatus.PENDING.value())
                .set(ProcessTask::getStatus, TaskStatus.CANCELED.value())
                .set(ProcessTask::getCompleteTime, new Date()));
    }

    private Date expireTime(Integer hours) {
        if (hours == null || hours <= 0) {
            return null;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.HOUR, hours);
        return calendar.getTime();
    }
}
