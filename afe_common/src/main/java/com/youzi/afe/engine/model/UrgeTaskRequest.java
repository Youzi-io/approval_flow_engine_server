package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "审批任务催办请求")
public class UrgeTaskRequest {
    @Schema(description = "审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "催办人用户标识", example = "user_001")
    private String operator;

    @Schema(description = "催办消息", example = "请尽快审批")
    private String message;
}
