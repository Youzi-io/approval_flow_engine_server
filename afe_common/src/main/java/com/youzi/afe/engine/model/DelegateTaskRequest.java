package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "审批任务委托请求")
public class DelegateTaskRequest {
    @Schema(description = "审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "委托人", example = "user_001")
    private String operator;

    @Schema(description = "被委托人", example = "user_002")
    private String delegatee;

    @Schema(description = "委托说明", example = "出差期间委托处理")
    private String comment;
}
