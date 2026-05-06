package com.youzi.afe.engine.model;

import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "流程引擎操作结果")
public class EngineResult {
    @Schema(description = "流程实例信息")
    private ProcessInstance instance;

    @Schema(description = "本次操作后生成或仍待处理的审批任务")
    private List<ProcessTask> tasks = new ArrayList<>();
}
