package com.youzi.afe.engine;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.youzi.afe.engine.context.ApprovalFlowContext;
import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.engine.enums.InstanceStatus;
import com.youzi.afe.engine.enums.NodeType;
import com.youzi.afe.engine.exception.ProcessEngineException;
import com.youzi.afe.engine.model.AddSignTaskRequest;
import com.youzi.afe.engine.model.CompleteTaskRequest;
import com.youzi.afe.engine.model.DelegateTaskRequest;
import com.youzi.afe.engine.model.EngineResult;
import com.youzi.afe.engine.model.MigrateProcessRequest;
import com.youzi.afe.engine.model.ProcessControlRequest;
import com.youzi.afe.engine.model.ProcessGraphResult;
import com.youzi.afe.engine.model.RejectTaskRequest;
import com.youzi.afe.engine.model.RemoveSignTaskRequest;
import com.youzi.afe.engine.model.StartProcessRequest;
import com.youzi.afe.engine.model.TimeoutHandleRequest;
import com.youzi.afe.engine.model.TransferTaskRequest;
import com.youzi.afe.engine.model.UrgeTaskRequest;
import com.youzi.afe.engine.service.NodeResolver;
import com.youzi.afe.engine.service.ProcessHistory;
import com.youzi.afe.engine.service.TaskManager;
import com.youzi.afe.engine.spi.ApprovalFlowNotificationSender;
import com.youzi.afe.engine.spi.ApprovalFlowWebhookPublisher;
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
    private static final TypeReference<List<Long>> LONG_LIST_TYPE = new TypeReference<>() {
    };

    private final ProcessDefinitionMapper definitionMapper;
    private final ProcessInstanceMapper instanceMapper;
    private final ProcessNodeMapper nodeMapper;
    private final ProcessExecutionMapper executionMapper;
    private final NodeResolver nodeResolver;
    private final TaskManager taskManager;
    private final ProcessHistory processHistory;
    private final JsonSupport jsonSupport;
    private final List<ApprovalFlowNotificationSender> notificationSenders;
    private final List<ApprovalFlowWebhookPublisher> webhookPublishers;

    public DefaultProcessEngine(ProcessDefinitionMapper definitionMapper, ProcessInstanceMapper instanceMapper,
                                ProcessNodeMapper nodeMapper, ProcessExecutionMapper executionMapper,
                                NodeResolver nodeResolver, TaskManager taskManager,
                                ProcessHistory processHistory, JsonSupport jsonSupport,
                                List<ApprovalFlowNotificationSender> notificationSenders,
                                List<ApprovalFlowWebhookPublisher> webhookPublishers) {
        this.definitionMapper = definitionMapper;
        this.instanceMapper = instanceMapper;
        this.nodeMapper = nodeMapper;
        this.executionMapper = executionMapper;
        this.nodeResolver = nodeResolver;
        this.taskManager = taskManager;
        this.processHistory = processHistory;
        this.jsonSupport = jsonSupport;
        this.notificationSenders = notificationSenders;
        this.webhookPublishers = webhookPublishers;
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
        publishWebhook(ExecutionAction.START, instance, null, request.getInitiator(), "start process");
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
        publishWebhook(ExecutionAction.COMPLETE, instance, task, request.getOperator(), request.getComment());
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
        publishWebhook(ExecutionAction.REJECT, instance, task, request.getOperator(), request.getComment());
        return new EngineResult(instance, tasks);
    }

    @Override
    public List<ProcessTask> getCurrentTasks(Long instanceId) {
        return taskManager.findPendingTasks(instanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessInstance withdrawProcess(ProcessControlRequest request) {
        validateInstanceControlRequest(request);
        ProcessInstance instance = requireRunningInstance(request.getInstanceId());
        taskManager.cancelPendingTasksAtInstance(instance.getId());
        instance.setStatus(InstanceStatus.CANCELED.value());
        instance.setEndTime(new Date());
        instanceMapper.updateById(instance);
        processHistory.record(instance, null, ExecutionAction.WITHDRAW, request.getOperator(), null, null,
                request.getComment());
        publishWebhook(ExecutionAction.WITHDRAW, instance, null, request.getOperator(), request.getComment());
        return instance;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessTask transferTask(TransferTaskRequest request) {
        if (request == null || request.getTaskId() == null) {
            throw new ProcessEngineException("taskId is required");
        }
        ProcessTask task = taskManager.transferTask(request.getTaskId(), request.getOperator(),
                request.getTargetAssignee(), request.getComment());
        ProcessInstance instance = requireRunningInstance(task.getInstanceId());
        processHistory.record(instance, task, ExecutionAction.TRANSFER, request.getOperator(), task.getNodeId(),
                task.getNodeId(), request.getComment());
        publishWebhook(ExecutionAction.TRANSFER, instance, task, request.getOperator(), request.getComment());
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessTask delegateTask(DelegateTaskRequest request) {
        if (request == null || request.getTaskId() == null) {
            throw new ProcessEngineException("taskId is required");
        }
        ProcessTask task = taskManager.delegateTask(request.getTaskId(), request.getOperator(), request.getDelegatee(),
                request.getComment());
        ProcessInstance instance = requireRunningInstance(task.getInstanceId());
        processHistory.record(instance, task, ExecutionAction.DELEGATE, request.getOperator(), task.getNodeId(),
                task.getNodeId(), request.getComment());
        publishWebhook(ExecutionAction.DELEGATE, instance, task, request.getOperator(), request.getComment());
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<ProcessTask> addSignTasks(AddSignTaskRequest request) {
        if (request == null || request.getTaskId() == null) {
            throw new ProcessEngineException("taskId is required");
        }
        List<ProcessTask> tasks = taskManager.addSignTasks(request.getTaskId(), request.getOperator(),
                request.getAssignees());
        ProcessInstance instance = requireRunningInstance(tasks.get(0).getInstanceId());
        processHistory.record(instance, tasks.get(0), ExecutionAction.ADD_SIGN, request.getOperator(),
                tasks.get(0).getNodeId(), tasks.get(0).getNodeId(), request.getComment());
        publishWebhook(ExecutionAction.ADD_SIGN, instance, tasks.get(0), request.getOperator(), request.getComment());
        return tasks;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessTask removeSignTask(RemoveSignTaskRequest request) {
        if (request == null || request.getTargetTaskId() == null) {
            throw new ProcessEngineException("targetTaskId is required");
        }
        ProcessTask task = taskManager.cancelTask(request.getTargetTaskId(), request.getOperator(),
                request.getComment());
        ProcessInstance instance = requireRunningInstance(task.getInstanceId());
        processHistory.record(instance, task, ExecutionAction.REMOVE_SIGN, request.getOperator(), task.getNodeId(),
                task.getNodeId(), request.getComment());
        publishWebhook(ExecutionAction.REMOVE_SIGN, instance, task, request.getOperator(), request.getComment());
        return task;
    }

    @Override
    public ProcessTask urgeTask(UrgeTaskRequest request) {
        if (request == null || request.getTaskId() == null) {
            throw new ProcessEngineException("taskId is required");
        }
        ProcessTask task = taskManager.findTask(request.getTaskId());
        ProcessInstance instance = requireRunningInstance(task.getInstanceId());
        processHistory.record(instance, task, ExecutionAction.URGE, request.getOperator(), task.getNodeId(),
                task.getNodeId(), request.getMessage());
        for (ApprovalFlowNotificationSender sender : notificationSenders) {
            sender.sendTaskUrged(task, request.getOperator(), request.getMessage());
        }
        publishWebhook(ExecutionAction.URGE, instance, task, request.getOperator(), request.getMessage());
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int handleTimeoutTasks(TimeoutHandleRequest request) {
        TimeoutHandleRequest timeoutRequest = request == null ? new TimeoutHandleRequest() : request;
        List<ProcessTask> tasks = ApprovalFlowContext.isTenantIgnored()
                ? ApprovalFlowContext.ignoreTenant(() -> taskManager.findExpiredPendingTasks(new Date()))
                : taskManager.findExpiredPendingTasks(new Date());
        int handled = 0;
        for (ProcessTask task : tasks) {
            String previousTenant = ApprovalFlowContext.getTenantId();
            boolean previousTenantIgnored = ApprovalFlowContext.isTenantIgnored();
            ApprovalFlowContext.setTenantIgnored(false);
            ApprovalFlowContext.setTenantId(task.getTenantId());
            try {
                ProcessInstance instance = requireRunningInstance(task.getInstanceId());
                if ("complete".equalsIgnoreCase(timeoutRequest.getAction())) {
                    completeTimeoutTask(task, instance, timeoutRequest);
                } else {
                    taskManager.rejectTaskBySystem(task, timeoutRequest.getOperator(), timeoutRequest.getComment());
                    instance.setStatus(InstanceStatus.REJECTED.value());
                    instance.setEndTime(new Date());
                    instanceMapper.updateById(instance);
                    processHistory.record(instance, task, ExecutionAction.TIMEOUT_REJECT, timeoutRequest.getOperator(),
                            task.getNodeId(), null, timeoutRequest.getComment());
                    publishWebhook(ExecutionAction.TIMEOUT_REJECT, instance, task, timeoutRequest.getOperator(),
                            timeoutRequest.getComment());
                }
                handled++;
            } finally {
                ApprovalFlowContext.setTenantId(previousTenant);
                ApprovalFlowContext.setTenantIgnored(previousTenantIgnored);
            }
        }
        return handled;
    }

    private void completeTimeoutTask(ProcessTask task, ProcessInstance instance, TimeoutHandleRequest request) {
        taskManager.completeTaskBySystem(task, request.getOperator(), request.getComment());
        Map<String, Object> variables = jsonSupport.toMap(instance.getVariables());
        boolean nodeCompleted = taskManager.checkMultiInstanceCompletion(task);
        if (!nodeCompleted) {
            processHistory.record(instance, task, ExecutionAction.TIMEOUT_COMPLETE, request.getOperator(),
                    task.getNodeId(), null, request.getComment());
            publishWebhook(ExecutionAction.TIMEOUT_COMPLETE, instance, task, request.getOperator(),
                    request.getComment());
            return;
        }
        ProcessNode currentNode = requireNode(task.getNodeId());
        List<ProcessNode> nextNodes = nodeResolver.resolveNextNodes(currentNode, variables);
        createTasksAndMove(instance, nextNodes, variables);
        recordTransition(instance, task, ExecutionAction.TIMEOUT_COMPLETE, request.getOperator(), currentNode.getId(),
                nextNodes, request.getComment());
        publishWebhook(ExecutionAction.TIMEOUT_COMPLETE, instance, task, request.getOperator(), request.getComment());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessInstance suspendProcess(ProcessControlRequest request) {
        validateInstanceControlRequest(request);
        ProcessInstance instance = requireRunningInstance(request.getInstanceId());
        instance.setStatus(InstanceStatus.SUSPENDED.value());
        instanceMapper.updateById(instance);
        processHistory.record(instance, null, ExecutionAction.SUSPEND, request.getOperator(), null, null,
                request.getComment());
        publishWebhook(ExecutionAction.SUSPEND, instance, null, request.getOperator(), request.getComment());
        return instance;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessInstance resumeProcess(ProcessControlRequest request) {
        validateInstanceControlRequest(request);
        ProcessInstance instance = instanceMapper.selectById(request.getInstanceId());
        if (instance == null) {
            throw new ProcessEngineException("Process instance not found: " + request.getInstanceId());
        }
        if (!InstanceStatus.SUSPENDED.value().equals(instance.getStatus())) {
            throw new ProcessEngineException("Process instance is not suspended: " + request.getInstanceId());
        }
        instance.setStatus(InstanceStatus.RUNNING.value());
        instanceMapper.updateById(instance);
        processHistory.record(instance, null, ExecutionAction.RESUME, request.getOperator(), null, null,
                request.getComment());
        publishWebhook(ExecutionAction.RESUME, instance, null, request.getOperator(), request.getComment());
        return instance;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessInstance terminateProcess(ProcessControlRequest request) {
        validateInstanceControlRequest(request);
        ProcessInstance instance = instanceMapper.selectById(request.getInstanceId());
        if (instance == null) {
            throw new ProcessEngineException("Process instance not found: " + request.getInstanceId());
        }
        if (instance.getEndTime() != null) {
            throw new ProcessEngineException("Process instance already ended: " + request.getInstanceId());
        }
        taskManager.cancelPendingTasksAtInstance(instance.getId());
        instance.setStatus(InstanceStatus.TERMINATED.value());
        instance.setEndTime(new Date());
        instanceMapper.updateById(instance);
        processHistory.record(instance, null, ExecutionAction.TERMINATE, request.getOperator(), null, null,
                request.getComment());
        publishWebhook(ExecutionAction.TERMINATE, instance, null, request.getOperator(), request.getComment());
        return instance;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProcessInstance migrateProcessVersion(MigrateProcessRequest request) {
        if (request == null || request.getInstanceId() == null || request.getTargetDefinitionId() == null) {
            throw new ProcessEngineException("instanceId and targetDefinitionId are required");
        }
        ProcessInstance instance = requireRunningInstance(request.getInstanceId());
        ProcessDefinition target = definitionMapper.selectById(request.getTargetDefinitionId());
        if (target == null || target.getStatus() == null || target.getStatus() != DEFINITION_STATUS_PUBLISHED) {
            throw new ProcessEngineException("Target published process definition not found: "
                    + request.getTargetDefinitionId());
        }
        instance.setDefinitionId(target.getId());
        instance.setDefinitionCode(target.getCode());
        instanceMapper.updateById(instance);
        processHistory.record(instance, null, ExecutionAction.MIGRATE, request.getOperator(), null, target.getStartNodeId(),
                request.getComment());
        publishWebhook(ExecutionAction.MIGRATE, instance, null, request.getOperator(), request.getComment());
        return instance;
    }

    @Override
    public ProcessGraphResult getProcessGraph(Long instanceId) {
        ProcessInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new ProcessEngineException("Process instance not found: " + instanceId);
        }
        ProcessDefinition definition = definitionMapper.selectById(instance.getDefinitionId());
        List<ProcessNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<ProcessNode>()
                .eq(ProcessNode::getDefinitionId, instance.getDefinitionId())
                .orderByAsc(ProcessNode::getSort)
                .orderByAsc(ProcessNode::getId));
        ProcessGraphResult result = new ProcessGraphResult();
        result.setDefinition(definition);
        result.setNodes(nodes);
        result.setCurrentNodeIds(jsonSupport.toList(instance.getCurrentNodeIds(), LONG_LIST_TYPE));
        result.setCurrentTasks(taskManager.findPendingTasks(instanceId));
        return result;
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
        List<ProcessTask> ccTasks = new ArrayList<>();
        List<ProcessNode> actionNodes = expandCcNodes(instance, nextNodes, variables, ccTasks);
        if (actionNodes.isEmpty()) {
            instance.setStatus(InstanceStatus.APPROVED.value());
            instance.setCurrentNodeIds(jsonSupport.toJson(List.of()));
            instance.setEndTime(new Date());
            instance.setVariables(jsonSupport.toJson(variables));
            instanceMapper.updateById(instance);
            return ccTasks;
        }
        List<ProcessTask> tasks = new ArrayList<>(ccTasks);
        for (ProcessNode nextNode : actionNodes) {
            tasks.addAll(taskManager.createTasksForNode(instance, nextNode, variables));
        }
        moveInstance(instance, actionNodes, variables);
        return tasks;
    }

    private List<ProcessNode> expandCcNodes(ProcessInstance instance, List<ProcessNode> nextNodes,
                                            Map<String, Object> variables, List<ProcessTask> ccTasks) {
        List<ProcessNode> actionNodes = new ArrayList<>();
        for (ProcessNode nextNode : nextNodes) {
            if (NodeType.CC.value().equals(nextNode.getNodeType())) {
                ccTasks.addAll(taskManager.createTasksForNode(instance, nextNode, variables));
                processHistory.record(instance, null, ExecutionAction.CC, null, nextNode.getId(), nextNode.getId(),
                        "cc task created");
                actionNodes.addAll(expandCcNodes(instance, nodeResolver.resolveNextNodes(nextNode, variables), variables,
                        ccTasks));
            } else {
                actionNodes.add(nextNode);
            }
        }
        return actionNodes;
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

    private void validateInstanceControlRequest(ProcessControlRequest request) {
        if (request == null || request.getInstanceId() == null) {
            throw new ProcessEngineException("instanceId is required");
        }
        if (request.getOperator() == null || request.getOperator().isBlank()) {
            throw new ProcessEngineException("operator is required");
        }
    }

    private void publishWebhook(ExecutionAction action, ProcessInstance instance, ProcessTask task, String operator,
                                String comment) {
        for (ApprovalFlowWebhookPublisher publisher : webhookPublishers) {
            publisher.publish(action, instance, task, operator, comment);
        }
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
