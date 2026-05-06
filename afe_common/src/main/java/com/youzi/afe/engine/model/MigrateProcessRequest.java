package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "流程实例版本迁移请求")
public class MigrateProcessRequest {
    @Schema(description = "流程实例 ID", example = "1")
    private Long instanceId;

    @Schema(description = "目标流程定义 ID", example = "2")
    private Long targetDefinitionId;

    @Schema(description = "操作人用户标识", example = "admin")
    private String operator;

    @Schema(description = "迁移说明", example = "迁移到最新流程版本")
    private String comment;
}
