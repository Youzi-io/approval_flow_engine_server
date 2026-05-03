package com.youzi.afe.engine;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.engine.enums.InstanceStatus;
import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.engine.model.CompleteTaskRequest;
import com.youzi.afe.engine.model.EngineResult;
import com.youzi.afe.engine.model.RejectTaskRequest;
import com.youzi.afe.engine.model.StartProcessRequest;
import com.youzi.afe.engine.service.NodeResolver;
import com.youzi.afe.engine.service.ProcessHistory;
import com.youzi.afe.engine.service.TaskManager;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessDefinition;
import com.youzi.afe.mysql.domain.ProcessExecution;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.mapper.ProcessDefinitionMapper;
import com.youzi.afe.mysql.mapper.ProcessExecutionMapper;
import com.youzi.afe.mysql.mapper.ProcessInstanceMapper;
import com.youzi.afe.mysql.mapper.ProcessNodeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Service
public class DefaultProcessEngine implements ProcessEngine {
    private static final int DEFINITION_STATUS_PUBLISHED = 1;

    private final ProcessDefinitionMapper definitionMapper;
    private final ProcessInstanceMapper instanceMapper;
    private final ProcessNodeMapper nodeMapper;
    private final ProcessExecutionMapper executionMapper;
    private final NodeResolver nodeResolver;
    private final TaskManager taskManager;
    private final ProcessHistory processHistory;
    private final JsonSupport jsonSupport;

    public DefaultProcessEngine(ProcessDefinitionMapper definitionMapper, ProcessInstanceMapper instanceMapper,
                                ProcessNodeMapper nodeMapper, ProcessExecutionMapper executionMapper,
                                NodeResolver nodeResolver, TaskManager taskManager,
                                ProcessHistory processHistory, JsonSupport jsonSupport) {
        this.definitionMapper = definitionMapper;
        this.instanceMapper = instanceMapper;
        this.nodeMapper = nodeMapper;
        this.executionMapper = executionMapper;
        this.nodeResolver = nodeResolver;
        this.taskManager = taskManager;
        this.processHistory = processHistory;
        this.jsonSupport = jsonSupport;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EngineResult startProcess(StartProcessRequest request) {
        validateStartRequest(request);
        ProcessDefinition definition = latestPublishedDefinition(request.getDefinitionCode());
        ProcessNode startNode = nodeResolver.findStartNode(definition.getId(), definition.getStartNodeId());

        ProcessInstance instance = new ProcessInstance();
        instance.setDefinitionId(definition.getId());
        instance.setDefinitionCode(definition.getCode());
        instance.setBusinessType(request.getBusinessType());
        instance.setBusinessId(request.getBusinessId());
        instance.setInitiator(request.getInitiator());
        instance.setStatus(InstanceStatus.RUNNING.value());
        instance.setVariables(jsonSupport.toJson(request.getVariables()));
        instance.setCurrentNodeIds(jsonSupport.toJson(List.of(startNode.getId())));
        instance.setStartTime(new Date());
        instanceMapper.insert(instance);

        List<ProcessNode> nextNodes = nodeResolver.resolveNextNodes(startNode, request.getVariables());
        List<ProcessTask> tasks = createTasksAndMove(instance, nextNodes, request.getVariables());
        recordTransition(instance, null, ExecutionAction.START, request.getInitiator(), startNode.getId(), nextNodes,
                "start process");
        return new EngineResult(instance, tasks);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EngineResult completeTask(CompleteTaskRequest request) {
        validateTaskRequest(request.getTaskId(), request.getOperator());
        ProcessTask task = taskManager.completeTask(request.getTaskId(), request.getOperator(), request.getComment());
        ProcessInstance instance = requireRunningInstance(task.getInstanceId());
        Map<String, Object> variables = mergeVariables(instance, request.getVariables());

        boolean nodeCompleted = taskManager.checkMultiInstanceCompletion(task);
        if (!nodeCompleted) {
            processHistory.record(instance, task, ExecutionAction.COMPLETE, request.getOperator(), task.getNodeId(), null,
                    request.getComment());
            return new EngineResult(instance, taskManager.findPendingTasks(instance.getId()));
        }

        ProcessNode currentNode = requireNode(task.getNodeId());
        List<ProcessNode> nextNodes = nodeResolver.resolveNextNodes(currentNode, variables);
        List<ProcessTask> nextTasks = createTasksAndMove(instance, nextNodes, variables);
        recordTransition(instance, task, ExecutionAction.COMPLETE, request.getOperator(), currentNode.getId(), nextNodes,
                request.getComment());
        return new EngineResult(instance, nextTasks);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EngineResult rejectTask(RejectTaskRequest request) {
        validateTaskRequest(request.getTaskId(), request.getOperator());
        ProcessTask task = taskManager.rejectTask(request.getTaskId(), request.getOperator(), request.getComment());
        ProcessInstance instance = requireRunningInstance(task.getInstanceId());
        Map<String, Object> variables = mergeVariables(instance, request.getVariables());

        Long targetNodeId = request.getRejectToNodeId() == null
                ? resolvePreviousNode(instance.getId(), task.getNodeId())
                : request.getRejectToNodeId();
        ProcessNode targetNode = requireNode(targetNodeId);
        taskManager.cancelPendingTasksAtNode(instance.getId(), task.getNodeId());

        List<ProcessTask> tasks = taskManager.createTasksForNode(instance, targetNode, variables);
        moveInstance(instance, List.of(targetNode), variables);
        processHistory.record(instance, task, ExecutionAction.REJECT, request.getOperator(), task.getNodeId(),
                targetNode.getId(), request.getComment());
        return new EngineResult(instance, tasks);
    }

    @Override
    public List<ProcessTask> getCurrentTasks(Long instanceId) {
        return taskManager.findPendingTasks(instanceId);
    }

    private ProcessDefinition latestPublishedDefinition(String definitionCode) {
        ProcessDefinition definition = definitionMapper.selectOne(new LambdaQueryWrapper<ProcessDefinition>()
                .eq(ProcessDefinition::getCode, definitionCode)
                .eq(ProcessDefinition::getStatus, DEFINITION_STATUS_PUBLISHED)
                .orderByDesc(ProcessDefinition::getVersion)
                .last("limit 1"));
        if (definition == null) {
            throw new ProcessEngineException("Published process definition not found: " + definitionCode);
        }
        return definition;
    }

    private List<ProcessTask> createTasksAndMove(ProcessInstance instance, List<ProcessNode> nextNodes,
                                                  Map<String, Object> variables) {
        if (nextNodes.isEmpty()) {
            instance.setStatus(InstanceStatus.APPROVED.value());
            instance.setCurrentNodeIds(jsonSupport.toJson(List.of()));
            instance.setEndTime(new Date());
            instance.setVariables(jsonSupport.toJson(variables));
            instanceMapper.updateById(instance);
            return List.of();
        }
        List<ProcessTask> tasks = new ArrayList<>();
        for (ProcessNode nextNode : nextNodes) {
            tasks.addAll(taskManager.createTasksForNode(instance, nextNode, variables));
        }
        moveInstance(instance, nextNodes, variables);
        return tasks;
    }

    private void moveInstance(ProcessInstance instance, List<ProcessNode> nodes, Map<String, Object> variables) {
        List<Long> nodeIds = nodes.stream().map(ProcessNode::getId).toList();
        instance.setCurrentNodeIds(jsonSupport.toJson(nodeIds));
        instance.setVariables(jsonSupport.toJson(variables));
        instanceMapper.updateById(instance);
    }

    private void recordTransition(ProcessInstance instance, ProcessTask task, ExecutionAction action, String operator,
                                  Long fromNodeId, List<ProcessNode> nextNodes, String comment) {
        if (nextNodes.isEmpty()) {
            processHistory.record(instance, task, action, operator, fromNodeId, null, comment);
            return;
        }
        for (ProcessNode node : nextNodes) {
            processHistory.record(instance, task, action, operator, fromNodeId, node.getId(), comment);
        }
    }

    private Map<String, Object> mergeVariables(ProcessInstance instance, Map<String, Object> incoming) {
        Map<String, Object> variables = jsonSupport.toMap(instance.getVariables());
        if (incoming != null) {
            variables.putAll(incoming);
        }
        instance.setVariables(jsonSupport.toJson(variables));
        return variables;
    }

    private Long resolvePreviousNode(Long instanceId, Long currentNodeId) {
        ProcessExecution execution = executionMapper.selectOne(new LambdaQueryWrapper<ProcessExecution>()
                .eq(ProcessExecution::getInstanceId, instanceId)
                .eq(ProcessExecution::getToNodeId, currentNodeId)
                .isNotNull(ProcessExecution::getFromNodeId)
                .orderByDesc(ProcessExecution::getCreateTime)
                .last("limit 1"));
        if (execution == null) {
            throw new ProcessEngineException("Previous node not found for current node: " + currentNodeId);
        }
        return execution.getFromNodeId();
    }

    private ProcessInstance requireRunningInstance(Long instanceId) {
        ProcessInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new ProcessEngineException("Process instance not found: " + instanceId);
        }
        if (!InstanceStatus.RUNNING.value().equals(instance.getStatus())) {
            throw new ProcessEngineException("Process instance is not running: " + instanceId);
        }
        return instance;
    }

    private ProcessNode requireNode(Long nodeId) {
        ProcessNode node = nodeMapper.selectById(nodeId);
        if (node == null) {
            throw new ProcessEngineException("Process node not found: " + nodeId);
        }
        return node;
    }

    private void validateStartRequest(StartProcessRequest request) {
        if (request == null || request.getDefinitionCode() == null || request.getDefinitionCode().isBlank()) {
            throw new ProcessEngineException("definitionCode is required");
        }
        if (request.getBusinessId() == null || request.getBusinessId().isBlank()) {
            throw new ProcessEngineException("businessId is required");
        }
        if (request.getInitiator() == null || request.getInitiator().isBlank()) {
            throw new ProcessEngineException("initiator is required");
        }
    }

    private void validateTaskRequest(Long taskId, String operator) {
        if (taskId == null) {
            throw new ProcessEngineException("taskId is required");
        }
        if (operator == null || operator.isBlank()) {
            throw new ProcessEngineException("operator is required");
        }
    }
}
