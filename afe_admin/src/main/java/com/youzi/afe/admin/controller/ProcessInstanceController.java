package com.youzi.afe.admin.controller;

import com.youzi.afe.admin.service.ApprovalFlowAdminService;
import com.youzi.afe.engine.model.EngineResult;
import com.youzi.afe.engine.model.StartProcessRequest;
import com.youzi.afe.mysql.domain.ProcessExecution;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessTask;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/process-instances")
@Tag(name = "流程实例管理", description = "发起审批流程实例，并查询流程实例、当前任务和执行历史。")
public class ProcessInstanceController {
    private final ApprovalFlowAdminService adminService;

    public ProcessInstanceController(ApprovalFlowAdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    @Operation(summary = "查询流程实例列表", description = "按流程编码、业务标识、实例状态和发起人筛选流程实例。")
    public List<ProcessInstance> listInstances(
            @Parameter(description = "流程定义编码", example = "leave_approval")
            @RequestParam(required = false) String definitionCode,
            @Parameter(description = "业务类型", example = "leave")
            @RequestParam(required = false) String businessType,
            @Parameter(description = "业务 ID", example = "BIZ202605060001")
            @RequestParam(required = false) String businessId,
            @Parameter(description = "实例状态：running、approved、rejected 等", example = "running")
            @RequestParam(required = false) String status,
            @Parameter(description = "发起人用户标识", example = "user_001")
            @RequestParam(required = false) String initiator) {
        return adminService.listInstances(definitionCode, businessType, businessId, status, initiator);
    }

    @PostMapping
    @Operation(summary = "发起审批流程", description = "根据已发布的流程定义编码创建流程实例，并生成首批待办任务。")
    public ResponseEntity<EngineResult> startProcess(@RequestBody StartProcessRequest request,
                                                     UriComponentsBuilder uriBuilder) {
        EngineResult result = adminService.startProcess(request);
        URI location = uriBuilder.path("/api/v1/process-instances/{id}")
                .buildAndExpand(result.getInstance().getId())
                .toUri();
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询流程实例详情")
    public ProcessInstance getInstance(
            @Parameter(description = "流程实例 ID", example = "1")
            @PathVariable Long id) {
        return adminService.getInstance(id);
    }

    @GetMapping("/{id}/tasks")
    @Operation(summary = "查询流程实例当前待办任务")
    public List<ProcessTask> getCurrentTasks(
            @Parameter(description = "流程实例 ID", example = "1")
            @PathVariable Long id) {
        return adminService.getCurrentTasks(id);
    }

    @GetMapping("/{id}/executions")
    @Operation(summary = "查询流程实例执行历史")
    public List<ProcessExecution> listExecutions(
            @Parameter(description = "流程实例 ID", example = "1")
            @PathVariable Long id) {
        return adminService.listExecutions(id);
    }
}
