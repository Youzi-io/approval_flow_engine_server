package com.youzi.afe.engine.service;

import com.youzi.afe.engine.context.ApprovalFlowContext;
import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessAuditLog;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.mapper.ProcessAuditLogMapper;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class ApprovalFlowAuditService {
    private final ProcessAuditLogMapper auditLogMapper;
    private final JsonSupport jsonSupport;

    public ApprovalFlowAuditService(ProcessAuditLogMapper auditLogMapper, JsonSupport jsonSupport) {
        this.auditLogMapper = auditLogMapper;
        this.jsonSupport = jsonSupport;
    }

    public void record(ProcessInstance instance, ProcessTask task, ExecutionAction action, String operator,
                       Long fromNodeId, Long toNodeId, String comment) {
        ProcessAuditLog auditLog = new ProcessAuditLog();
        auditLog.setInstanceId(instance == null ? null : instance.getId());
        auditLog.setTaskId(task == null ? null : task.getId());
        auditLog.setAction(action.value());
        auditLog.setOperator(operator);
        auditLog.setResourceType(task == null ? "process_instance" : "process_task");
        auditLog.setResourceId(resourceId(instance, task));
        auditLog.setRequestId(ApprovalFlowContext.getRequestId());
        auditLog.setClientIp(ApprovalFlowContext.getClientIp());
        auditLog.setComment(comment);
        auditLog.setDetail(detail(instance, task, fromNodeId, toNodeId));
        auditLog.setCreateTime(new Date());
        auditLogMapper.insert(auditLog);
    }

    private String resourceId(ProcessInstance instance, ProcessTask task) {
        if (task != null && task.getId() != null) {
            return String.valueOf(task.getId());
        }
        if (instance != null && instance.getId() != null) {
            return String.valueOf(instance.getId());
        }
        return null;
    }

    private String detail(ProcessInstance instance, ProcessTask task, Long fromNodeId, Long toNodeId) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("fromNodeId", fromNodeId);
        detail.put("toNodeId", toNodeId);
        if (instance != null) {
            detail.put("instanceStatus", instance.getStatus());
            detail.put("definitionCode", instance.getDefinitionCode());
            detail.put("businessType", instance.getBusinessType());
            detail.put("businessId", instance.getBusinessId());
        }
        if (task != null) {
            detail.put("taskStatus", task.getStatus());
            detail.put("assignee", task.getAssignee());
            detail.put("taskType", task.getTaskType());
        }
        return jsonSupport.toJson(detail);
    }
}
