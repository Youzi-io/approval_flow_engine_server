package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
@Schema(description = "审批任务驳回请求")
public class RejectTaskRequest {
    @Schema(description = "审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "操作人用户标识，必须是当前任务审批人", example = "user_001")
    private String operator;

    @Schema(description = "驳回意见", example = "资料不完整，请补充后重新提交")
    private String comment;

    @Schema(description = "驳回目标节点 ID；不传则自动驳回到上一节点", example = "2")
    private Long rejectToNodeId;

    @Schema(description = "本次驳回补充或覆盖的流程变量", example = "{\"reason\":\"missing_document\"}")
    private Map<String, Object> variables = new HashMap<>();
}
