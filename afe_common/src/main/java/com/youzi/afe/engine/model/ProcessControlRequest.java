package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "流程实例控制请求")
public class ProcessControlRequest {
    @Schema(description = "流程实例 ID", example = "1")
    private Long instanceId;

    @Schema(description = "操作人用户标识", example = "user_001")
    private String operator;

    @Schema(description = "操作原因或备注", example = "业务撤销申请")
    private String comment;
}
