package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(description = "审批任务加签请求")
public class AddSignTaskRequest {
    @Schema(description = "当前审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "操作人用户标识", example = "user_001")
    private String operator;

    @Schema(description = "加签审批人列表", example = "[\"user_002\",\"user_003\"]")
    private List<String> assignees = new ArrayList<>();

    @Schema(description = "加签说明", example = "需要财务共同确认")
    private String comment;
}
