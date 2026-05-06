package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
@Schema(description = "审批任务通过请求")
public class CompleteTaskRequest {
    @Schema(description = "审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "操作人用户标识，必须是当前任务审批人", example = "user_001")
    private String operator;

    @Schema(description = "审批意见", example = "同意")
    private String comment;

    @Schema(description = "本次审批补充或覆盖的流程变量", example = "{\"approvedAmount\":1500}")
    private Map<String, Object> variables = new HashMap<>();
}
