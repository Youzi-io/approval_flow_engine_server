package com.youzi.afe.admin.controller;

import com.youzi.afe.admin.dto.ProcessNodeRequest;
import com.youzi.afe.admin.service.ApprovalFlowAdminService;
import com.youzi.afe.mysql.domain.ProcessNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/process-nodes")
@Tag(name = "流程节点管理", description = "按节点 ID 查询、更新和删除审批流程节点。")
public class ProcessNodeController {
    private final ApprovalFlowAdminService adminService;

    public ProcessNodeController(ApprovalFlowAdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询流程节点详情")
    public ProcessNode getNode(
            @Parameter(description = "流程节点 ID", example = "1")
            @PathVariable Long id) {
        return adminService.getNode(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新流程节点")
    public ProcessNode updateNode(
            @Parameter(description = "流程节点 ID", example = "1")
            @PathVariable Long id,
            @RequestBody ProcessNodeRequest request) {
        return adminService.updateNode(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除流程节点", description = "删除没有审批任务引用的流程节点。")
    public ResponseEntity<Void> deleteNode(
            @Parameter(description = "流程节点 ID", example = "1")
            @PathVariable Long id) {
        adminService.deleteNode(id);
        return ResponseEntity.noContent().build();
    }
}
