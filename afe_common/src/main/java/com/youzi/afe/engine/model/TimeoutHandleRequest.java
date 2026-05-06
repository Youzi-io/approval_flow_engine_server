package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "超时任务处理请求")
public class TimeoutHandleRequest {
    @Schema(description = "处理动作：complete 自动通过，reject 自动驳回", example = "reject")
    private String action = "reject";

    @Schema(description = "系统操作人标识", example = "system")
    private String operator = "system";

    @Schema(description = "超时处理备注", example = "任务超时自动处理")
    private String comment = "timeout handled";
}
