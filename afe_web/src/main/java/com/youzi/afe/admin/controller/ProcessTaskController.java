package com.youzi.afe.admin.controller;

import com.youzi.afe.admin.dto.TaskActionRequest;
import com.youzi.afe.admin.service.ApprovalFlowAdminService;
import com.youzi.afe.engine.model.AddSignTaskRequest;
import com.youzi.afe.engine.model.DelegateTaskRequest;
import com.youzi.afe.engine.model.EngineResult;
import com.youzi.afe.engine.model.RemoveSignTaskRequest;
import com.youzi.afe.engine.model.TimeoutHandleRequest;
import com.youzi.afe.engine.model.TransferTaskRequest;
import com.youzi.afe.engine.model.UrgeTaskRequest;
import com.youzi.afe.mysql.domain.ProcessTask;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/process-tasks")
@Tag(name = "审批任务管理", description = "查询审批任务，并完成审批通过或驳回操作。")
public class ProcessTaskController {
    private final ApprovalFlowAdminService adminService;

    public ProcessTaskController(ApprovalFlowAdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    @Operation(summary = "查询审批任务列表", description = "按流程实例、审批人和任务状态筛选审批任务。")
    public List<ProcessTask> listTasks(
            @Parameter(description = "流程实例 ID", example = "1")
            @RequestParam(required = false) Long instanceId,
            @Parameter(description = "审批人用户标识", example = "user_001")
            @RequestParam(required = false) String assignee,
            @Parameter(description = "任务状态：pending、approved、rejected、canceled 等", example = "pending")
            @RequestParam(required = false) String status) {
        return adminService.listTasks(instanceId, assignee, status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询审批任务详情")
    public ProcessTask getTask(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id) {
        return adminService.getTask(id);
    }

    @PostMapping("/{id}/completion")
    @Operation(summary = "审批任务通过", description = "当前审批人同意任务，流程会继续流转到下一个节点。")
    public EngineResult completeTask(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id,
            @RequestBody(required = false) TaskActionRequest request) {
        return adminService.completeTask(id, request);
    }

    @PostMapping("/{id}/rejection")
    @Operation(summary = "审批任务驳回", description = "当前审批人驳回任务，可指定驳回节点，不指定则回到上一节点。")
    public EngineResult rejectTask(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id,
            @RequestBody(required = false) TaskActionRequest request) {
        return adminService.rejectTask(id, request);
    }

    @PostMapping("/{id}/transfer")
    @Operation(summary = "审批任务转交", description = "把当前待办任务转交给新的审批人。")
    public ProcessTask transferTask(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id,
            @RequestBody TransferTaskRequest request) {
        return adminService.transferTask(id, request);
    }

    @PostMapping("/{id}/delegation")
    @Operation(summary = "审批任务委托", description = "当前审批人委托他人处理，原任务标记为已委托并生成委托任务。")
    public ProcessTask delegateTask(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id,
            @RequestBody DelegateTaskRequest request) {
        return adminService.delegateTask(id, request);
    }

    @PostMapping("/{id}/add-sign")
    @Operation(summary = "审批任务加签", description = "基于当前审批任务追加一个或多个加签任务。")
    public List<ProcessTask> addSignTasks(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id,
            @RequestBody AddSignTaskRequest request) {
        return adminService.addSignTasks(id, request);
    }

    @PostMapping("/{id}/remove-sign")
    @Operation(summary = "审批任务减签", description = "取消一个仍处于待处理状态的加签任务。")
    public ProcessTask removeSignTask(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id,
            @RequestBody RemoveSignTaskRequest request) {
        return adminService.removeSignTask(id, request);
    }

    @PostMapping("/{id}/urge")
    @Operation(summary = "审批任务催办", description = "记录催办操作，并通过通知 SPI 发送催办消息。")
    public ProcessTask urgeTask(
            @Parameter(description = "审批任务 ID", example = "1")
            @PathVariable Long id,
            @RequestBody UrgeTaskRequest request) {
        return adminService.urgeTask(id, request);
    }

    @PostMapping("/timeout-handling")
    @Operation(summary = "处理超时审批任务", description = "批量扫描已过期待办任务，并按请求策略自动通过或自动驳回。")
    public int handleTimeoutTasks(@RequestBody(required = false) TimeoutHandleRequest request) {
        return adminService.handleTimeoutTasks(request);
    }
}
