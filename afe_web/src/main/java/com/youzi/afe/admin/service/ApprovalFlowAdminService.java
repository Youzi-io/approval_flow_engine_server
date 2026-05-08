package com.youzi.afe.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.youzi.afe.admin.dto.ProcessDefinitionRequest;
import com.youzi.afe.admin.dto.ProcessNodeRequest;
import com.youzi.afe.admin.dto.TaskActionRequest;
import com.youzi.afe.admin.web.ResourceNotFoundException;
import com.youzi.afe.engine.ProcessEngine;
import com.youzi.afe.engine.enums.NodeType;
import com.youzi.afe.engine.model.CompleteTaskRequest;
import com.youzi.afe.engine.model.AddSignTaskRequest;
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
import com.youzi.afe.engine.service.ApprovalFlowDataPermissionManager;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessDefinition;
import com.youzi.afe.mysql.domain.ProcessAuditLog;
import com.youzi.afe.mysql.domain.ProcessExecution;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNode;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.mapper.ProcessDefinitionMapper;
import com.youzi.afe.mysql.mapper.ProcessAuditLogMapper;
import com.youzi.afe.mysql.mapper.ProcessExecutionMapper;
import com.youzi.afe.mysql.mapper.ProcessInstanceMapper;
import com.youzi.afe.mysql.mapper.ProcessNodeMapper;
import com.youzi.afe.mysql.mapper.ProcessTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
public class ApprovalFlowAdminService {
    private static final int DEFINITION_STATUS_DRAFT = 0;
    private static final int DEFINITION_STATUS_PUBLISHED = 1;

    private final ProcessEngine processEngine;
    private final ProcessDefinitionMapper definitionMapper;
    private final ProcessNodeMapper nodeMapper;
    private final ProcessInstanceMapper instanceMapper;
    private final ProcessTaskMapper taskMapper;
    private final ProcessExecutionMapper executionMapper;
    private final ProcessAuditLogMapper auditLogMapper;
    private final JsonSupport jsonSupport;
    private final ApprovalFlowDataPermissionManager dataPermissionManager;

    public ApprovalFlowAdminService(ProcessEngine processEngine,
                                    ProcessDefinitionMapper definitionMapper,
                                    ProcessNodeMapper nodeMapper,
                                    ProcessInstanceMapper instanceMapper,
                                    ProcessTaskMapper taskMapper,
                                    ProcessExecutionMapper executionMapper,
                                    ProcessAuditLogMapper auditLogMapper,
                                    JsonSupport jsonSupport,
                                    ApprovalFlowDataPermissionManager dataPermissionManager) {
        this.processEngine = processEngine;
        this.definitionMapper = definitionMapper;
        this.nodeMapper = nodeMapper;
        this.instanceMapper = instanceMapper;
        this.taskMapper = taskMapper;
        this.executionMapper = executionMapper;
        this.auditLogMapper = auditLogMapper;
        this.jsonSupport = jsonSupport;
        this.dataPermissionManager = dataPermissionManager;
    }

    public List<ProcessDefinition> listDefinitions(String code, Integer status) {
        return definitionMapper.selectList(new LambdaQueryWrapper<ProcessDefinition>()
                .eq(hasText(code), ProcessDefinition::getCode, code)
                .eq(status != null, ProcessDefinition::getStatus, status)
                .orderByAsc(ProcessDefinition::getCode)
                .orderByDesc(ProcessDefinition::getVersion)
                .orderByDesc(ProcessDefinition::getId));
    }

    public ProcessDefinition getDefinition(Long id) {
        ProcessDefinition definition = definitionMapper.selectById(id);
        if (definition == null) {
            throw new ResourceNotFoundException("Process definition not found: " + id);
        }
        return definition;
    }

    @Transactional(rollbackFor = Exception.class)
    public ProcessDefinition createDefinition(ProcessDefinitionRequest request) {
        validateDefinitionRequest(request);
        ProcessDefinition definition = new ProcessDefinition();
        definition.setCode(request.getCode());
        definition.setName(request.getName());
        definition.setVersion(request.getVersion() == null ? 1 : request.getVersion());
        definition.setStatus(request.getStatus() == null ? DEFINITION_STATUS_DRAFT : request.getStatus());
        definition.setFormConfig(jsonField(request.getFormConfig()));
        definition.setStartNodeId(request.getStartNodeId());
        definition.setCreatedAt(new Date());
        if (definition.getStatus() == DEFINITION_STATUS_PUBLISHED) {
            definition.setPublishedAt(new Date());
        }
        definitionMapper.insert(definition);
        return definition;
    }

    @Transactional(rollbackFor = Exception.class)
    public ProcessDefinition updateDefinition(Long id, ProcessDefinitionRequest request) {
        validateDefinitionRequest(request);
        ProcessDefinition definition = getDefinition(id);
        definition.setCode(request.getCode());
        definition.setName(request.getName());
        definition.setVersion(request.getVersion() == null ? definition.getVersion() : request.getVersion());
        definition.setStatus(request.getStatus() == null ? definition.getStatus() : request.getStatus());
        definition.setFormConfig(jsonField(request.getFormConfig()));
        definition.setStartNodeId(request.getStartNodeId());
        if (definition.getStatus() == DEFINITION_STATUS_PUBLISHED && definition.getPublishedAt() == null) {
            definition.setPublishedAt(new Date());
        }
        definitionMapper.updateById(definition);
        return getDefinition(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDefinition(Long id) {
        getDefinition(id);
        Long instanceCount = instanceMapper.selectCount(new LambdaQueryWrapper<ProcessInstance>()
                .eq(ProcessInstance::getDefinitionId, id));
        if (instanceCount > 0) {
            throw new IllegalArgumentException("Process definition has instances and cannot be deleted: " + id);
        }
        nodeMapper.delete(new LambdaQueryWrapper<ProcessNode>().eq(ProcessNode::getDefinitionId, id));
        definitionMapper.deleteById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public ProcessDefinition publishDefinition(Long id) {
        ProcessDefinition definition = getDefinition(id);
        Long startNodeId = resolveStartNodeId(definition);
        definition.setStartNodeId(startNodeId);
        definition.setStatus(DEFINITION_STATUS_PUBLISHED);
        definition.setPublishedAt(new Date());
        definitionMapper.updateById(definition);
        return getDefinition(id);
    }

    public List<ProcessNode> listNodes(Long definitionId) {
        getDefinition(definitionId);
        return nodeMapper.selectList(new LambdaQueryWrapper<ProcessNode>()
                .eq(ProcessNode::getDefinitionId, definitionId)
                .orderByAsc(ProcessNode::getSort)
                .orderByAsc(ProcessNode::getId));
    }

    public ProcessNode getNode(Long id) {
        ProcessNode node = nodeMapper.selectById(id);
        if (node == null) {
            throw new ResourceNotFoundException("Process node not found: " + id);
        }
        return node;
    }

    @Transactional(rollbackFor = Exception.class)
    public ProcessNode createNode(Long definitionId, ProcessNodeRequest request) {
        ProcessDefinition definition = getDefinition(definitionId);
        validateNodeRequest(request);
        ProcessNode node = new ProcessNode();
        fillNode(node, definitionId, request);
        nodeMapper.insert(node);
        updateStartNodeIfNecessary(definition, node);
        return node;
    }

    @Transactional(rollbackFor = Exception.class)
    public ProcessNode updateNode(Long id, ProcessNodeRequest request) {
        validateNodeRequest(request);
        ProcessNode node = getNode(id);
        fillNode(node, node.getDefinitionId(), request);
        nodeMapper.updateById(node);
        updateStartNodeIfNecessary(getDefinition(node.getDefinitionId()), node);
        return getNode(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteNode(Long id) {
        ProcessNode node = getNode(id);
        Long taskCount = taskMapper.selectCount(new LambdaQueryWrapper<ProcessTask>()
                .eq(ProcessTask::getNodeId, id));
        if (taskCount > 0) {
            throw new IllegalArgumentException("Process node has tasks and cannot be deleted: " + id);
        }
        nodeMapper.deleteById(id);
        definitionMapper.update(null, new LambdaUpdateWrapper<ProcessDefinition>()
                .eq(ProcessDefinition::getId, node.getDefinitionId())
                .eq(ProcessDefinition::getStartNodeId, id)
                .set(ProcessDefinition::getStartNodeId, null));
    }

    public EngineResult startProcess(StartProcessRequest request) {
        return processEngine.startProcess(request);
    }

    public List<ProcessInstance> listInstances(String definitionCode, String businessType, String businessId,
                                               String status, String initiator) {
        return instanceMapper.selectList(new LambdaQueryWrapper<ProcessInstance>()
                .eq(hasText(definitionCode), ProcessInstance::getDefinitionCode, definitionCode)
                .eq(hasText(businessType), ProcessInstance::getBusinessType, businessType)
                .eq(hasText(businessId), ProcessInstance::getBusinessId, businessId)
                .eq(hasText(status), ProcessInstance::getStatus, status)
                .eq(hasText(initiator), ProcessInstance::getInitiator, initiator)
                .orderByDesc(ProcessInstance::getId))
                .stream()
                .filter(dataPermissionManager::canReadInstance)
                .toList();
    }

    public ProcessInstance getInstance(Long id) {
        ProcessInstance instance = instanceMapper.selectById(id);
        if (instance == null) {
            throw new ResourceNotFoundException("Process instance not found: " + id);
        }
        dataPermissionManager.assertCanReadInstance(instance);
        return instance;
    }

    public List<ProcessTask> getCurrentTasks(Long instanceId) {
        getInstance(instanceId);
        return processEngine.getCurrentTasks(instanceId)
                .stream()
                .filter(dataPermissionManager::canReadTask)
                .toList();
    }

    public List<ProcessExecution> listExecutions(Long instanceId) {
        getInstance(instanceId);
        return executionMapper.selectList(new LambdaQueryWrapper<ProcessExecution>()
                .eq(ProcessExecution::getInstanceId, instanceId)
                .orderByAsc(ProcessExecution::getCreateTime)
                .orderByAsc(ProcessExecution::getId));
    }

    public List<ProcessAuditLog> listAuditLogs(Long instanceId) {
        getInstance(instanceId);
        return auditLogMapper.selectList(new LambdaQueryWrapper<ProcessAuditLog>()
                .eq(ProcessAuditLog::getInstanceId, instanceId)
                .orderByAsc(ProcessAuditLog::getCreateTime)
                .orderByAsc(ProcessAuditLog::getId));
    }

    public ProcessGraphResult getProcessGraph(Long instanceId) {
        getInstance(instanceId);
        return processEngine.getProcessGraph(instanceId);
    }

    public ProcessInstance withdrawProcess(Long instanceId, ProcessControlRequest request) {
        ProcessControlRequest controlRequest = controlRequest(instanceId, request);
        return processEngine.withdrawProcess(controlRequest);
    }

    public ProcessInstance suspendProcess(Long instanceId, ProcessControlRequest request) {
        ProcessControlRequest controlRequest = controlRequest(instanceId, request);
        return processEngine.suspendProcess(controlRequest);
    }

    public ProcessInstance resumeProcess(Long instanceId, ProcessControlRequest request) {
        ProcessControlRequest controlRequest = controlRequest(instanceId, request);
        return processEngine.resumeProcess(controlRequest);
    }

    public ProcessInstance terminateProcess(Long instanceId, ProcessControlRequest request) {
        ProcessControlRequest controlRequest = controlRequest(instanceId, request);
        return processEngine.terminateProcess(controlRequest);
    }

    public ProcessInstance migrateProcessVersion(Long instanceId, MigrateProcessRequest request) {
        MigrateProcessRequest migrateRequest = request == null ? new MigrateProcessRequest() : request;
        migrateRequest.setInstanceId(instanceId);
        return processEngine.migrateProcessVersion(migrateRequest);
    }

    public List<ProcessTask> listTasks(Long instanceId, String assignee, String status) {
        return taskMapper.selectList(new LambdaQueryWrapper<ProcessTask>()
                .eq(instanceId != null, ProcessTask::getInstanceId, instanceId)
                .eq(hasText(assignee), ProcessTask::getAssignee, assignee)
                .eq(hasText(status), ProcessTask::getStatus, status)
                .orderByDesc(ProcessTask::getId))
                .stream()
                .filter(dataPermissionManager::canReadTask)
                .toList();
    }

    public ProcessTask getTask(Long id) {
        ProcessTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new ResourceNotFoundException("Process task not found: " + id);
        }
        dataPermissionManager.assertCanReadTask(task);
        return task;
    }

    public EngineResult completeTask(Long taskId, TaskActionRequest request) {
        TaskActionRequest actionRequest = request == null ? new TaskActionRequest() : request;
        CompleteTaskRequest completeRequest = new CompleteTaskRequest();
        completeRequest.setTaskId(taskId);
        completeRequest.setOperator(actionRequest.getOperator());
        completeRequest.setComment(actionRequest.getComment());
        completeRequest.setVariables(actionRequest.getVariables());
        return processEngine.completeTask(completeRequest);
    }

    public EngineResult rejectTask(Long taskId, TaskActionRequest request) {
        TaskActionRequest actionRequest = request == null ? new TaskActionRequest() : request;
        RejectTaskRequest rejectRequest = new RejectTaskRequest();
        rejectRequest.setTaskId(taskId);
        rejectRequest.setOperator(actionRequest.getOperator());
        rejectRequest.setComment(actionRequest.getComment());
        rejectRequest.setRejectToNodeId(actionRequest.getRejectToNodeId());
        rejectRequest.setVariables(actionRequest.getVariables());
        return processEngine.rejectTask(rejectRequest);
    }

    public ProcessTask transferTask(Long taskId, TransferTaskRequest request) {
        TransferTaskRequest transferRequest = request == null ? new TransferTaskRequest() : request;
        transferRequest.setTaskId(taskId);
        return processEngine.transferTask(transferRequest);
    }

    public ProcessTask delegateTask(Long taskId, DelegateTaskRequest request) {
        DelegateTaskRequest delegateRequest = request == null ? new DelegateTaskRequest() : request;
        delegateRequest.setTaskId(taskId);
        return processEngine.delegateTask(delegateRequest);
    }

    public List<ProcessTask> addSignTasks(Long taskId, AddSignTaskRequest request) {
        AddSignTaskRequest addSignRequest = request == null ? new AddSignTaskRequest() : request;
        addSignRequest.setTaskId(taskId);
        return processEngine.addSignTasks(addSignRequest);
    }

    public ProcessTask removeSignTask(Long taskId, RemoveSignTaskRequest request) {
        RemoveSignTaskRequest removeSignRequest = request == null ? new RemoveSignTaskRequest() : request;
        removeSignRequest.setTaskId(taskId);
        return processEngine.removeSignTask(removeSignRequest);
    }

    public ProcessTask urgeTask(Long taskId, UrgeTaskRequest request) {
        UrgeTaskRequest urgeRequest = request == null ? new UrgeTaskRequest() : request;
        urgeRequest.setTaskId(taskId);
        return processEngine.urgeTask(urgeRequest);
    }

    public int handleTimeoutTasks(TimeoutHandleRequest request) {
        return processEngine.handleTimeoutTasks(request);
    }

    private void fillNode(ProcessNode node, Long definitionId, ProcessNodeRequest request) {
        node.setDefinitionId(definitionId);
        node.setNodeCode(request.getNodeCode());
        node.setNodeName(request.getNodeName());
        node.setNodeType(request.getNodeType());
        node.setApproverType(request.getApproverType());
        node.setApproverValue(jsonField(request.getApproverValue()));
        node.setMultiInstance(request.getMultiInstance());
        node.setConditionExpression(request.getConditionExpression());
        node.setOutgoingEdges(jsonField(request.getOutgoingEdges()));
        node.setTimeLimit(request.getTimeLimit());
        node.setSort(request.getSort());
    }

    private void updateStartNodeIfNecessary(ProcessDefinition definition, ProcessNode node) {
        if (!NodeType.START.value().equals(node.getNodeType())) {
            return;
        }
        if (definition.getStartNodeId() != null && definition.getStartNodeId().equals(node.getId())) {
            return;
        }
        definition.setStartNodeId(node.getId());
        definitionMapper.updateById(definition);
    }

    private Long resolveStartNodeId(ProcessDefinition definition) {
        if (definition.getStartNodeId() != null && nodeMapper.selectById(definition.getStartNodeId()) != null) {
            return definition.getStartNodeId();
        }
        ProcessNode startNode = nodeMapper.selectOne(new LambdaQueryWrapper<ProcessNode>()
                .eq(ProcessNode::getDefinitionId, definition.getId())
                .eq(ProcessNode::getNodeType, NodeType.START.value())
                .last("limit 1"));
        if (startNode == null) {
            throw new IllegalArgumentException("Process definition has no start node: " + definition.getId());
        }
        return startNode.getId();
    }

    private void validateDefinitionRequest(ProcessDefinitionRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (!hasText(request.getCode())) {
            throw new IllegalArgumentException("code is required");
        }
        if (!hasText(request.getName())) {
            throw new IllegalArgumentException("name is required");
        }
        if (request.getVersion() != null && request.getVersion() <= 0) {
            throw new IllegalArgumentException("version must be greater than zero");
        }
    }

    private void validateNodeRequest(ProcessNodeRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (!hasText(request.getNodeCode())) {
            throw new IllegalArgumentException("nodeCode is required");
        }
        if (!hasText(request.getNodeName())) {
            throw new IllegalArgumentException("nodeName is required");
        }
        if (!hasText(request.getNodeType())) {
            throw new IllegalArgumentException("nodeType is required");
        }
    }

    private String jsonField(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String stringValue) {
            return stringValue;
        }
        return jsonSupport.toJson(value);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private ProcessControlRequest controlRequest(Long instanceId, ProcessControlRequest request) {
        ProcessControlRequest controlRequest = request == null ? new ProcessControlRequest() : request;
        controlRequest.setInstanceId(instanceId);
        return controlRequest;
    }
}
