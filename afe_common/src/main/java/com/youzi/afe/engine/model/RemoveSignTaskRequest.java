package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "审批任务减签请求")
public class RemoveSignTaskRequest {
    @Schema(description = "当前审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "操作人用户标识", example = "user_001")
    private String operator;

    @Schema(description = "需要取消的加签任务 ID", example = "2")
    private Long targetTaskId;

    @Schema(description = "减签说明", example = "无需财务确认")
    private String comment;
}
