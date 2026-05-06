package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "审批任务转交请求")
public class TransferTaskRequest {
    @Schema(description = "审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "当前操作人", example = "user_001")
    private String operator;

    @Schema(description = "转交后的审批人", example = "user_002")
    private String targetAssignee;

    @Schema(description = "转交说明", example = "由同组审批人处理")
    private String comment;
}
