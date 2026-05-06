package com.youzi.afe.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.HashMap;
import java.util.Map;

@Schema(description = "审批任务处理请求")
public class TaskActionRequest {
    @Schema(description = "操作人用户标识，必须是当前任务审批人", example = "user_001")
    private String operator;

    @Schema(description = "审批意见", example = "同意")
    private String comment;

    @Schema(description = "驳回目标节点 ID；不传则默认驳回到上一节点")
    private Long rejectToNodeId;

    @Schema(description = "本次操作需要合并到流程实例中的变量", example = "{\"amount\":1500}")
    private Map<String, Object> variables = new HashMap<>();

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Long getRejectToNodeId() {
        return rejectToNodeId;
    }

    public void setRejectToNodeId(Long rejectToNodeId) {
        this.rejectToNodeId = rejectToNodeId;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables == null ? new HashMap<>() : variables;
    }
}
