package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
@Schema(description = "发起审批流程请求")
public class StartProcessRequest {
    @Schema(description = "流程定义编码，会使用该编码下最新已发布版本", example = "leave_approval")
    private String definitionCode;

    @Schema(description = "业务类型", example = "leave")
    private String businessType;

    @Schema(description = "业务 ID", example = "BIZ202605060001")
    private String businessId;

    @Schema(description = "发起人用户标识", example = "user_001")
    private String initiator;

    @Schema(description = "流程变量，会在条件判断和审批人解析中使用", example = "{\"amount\":1500,\"days\":2}")
    private Map<String, Object> variables = new HashMap<>();
}
