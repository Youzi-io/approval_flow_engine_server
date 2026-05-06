package com.youzi.afe.engine.model;

import com.youzi.afe.mysql.domain.ProcessDefinition;
import com.youzi.afe.mysql.domain.ProcessNode;
import com.youzi.afe.mysql.domain.ProcessTask;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(description = "流程图查询结果")
public class ProcessGraphResult {
    @Schema(description = "流程定义")
    private ProcessDefinition definition;

    @Schema(description = "流程节点列表")
    private List<ProcessNode> nodes = new ArrayList<>();

    @Schema(description = "当前高亮节点 ID 列表")
    private List<Long> currentNodeIds = new ArrayList<>();

    @Schema(description = "当前待处理任务")
    private List<ProcessTask> currentTasks = new ArrayList<>();
}
