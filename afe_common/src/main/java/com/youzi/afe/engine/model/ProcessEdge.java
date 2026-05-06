package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "流程节点出边配置")
public class ProcessEdge {
    @Schema(description = "目标节点 ID，兼容旧字段", example = "2")
    private Long nodeId;

    @Schema(description = "目标节点 ID", example = "2")
    private Long targetNodeId;

    @Schema(description = "边条件表达式；为空表示无条件流转", example = "amount > 1000")
    private String condition;

    public Long targetId() {
        return targetNodeId != null ? targetNodeId : nodeId;
    }
}
