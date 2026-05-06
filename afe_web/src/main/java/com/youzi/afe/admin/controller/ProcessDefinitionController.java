package com.youzi.afe.admin.controller;

import com.youzi.afe.admin.dto.ProcessDefinitionRequest;
import com.youzi.afe.admin.dto.ProcessNodeRequest;
import com.youzi.afe.admin.service.ApprovalFlowAdminService;
import com.youzi.afe.mysql.domain.ProcessDefinition;
import com.youzi.afe.mysql.domain.ProcessNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/process-definitions")
@Tag(name = "流程定义管理", description = "维护审批流程定义、发布流程，以及维护流程定义下的节点。")
public class ProcessDefinitionController {
    private final ApprovalFlowAdminService adminService;

    public ProcessDefinitionController(ApprovalFlowAdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    @Operation(summary = "查询流程定义列表", description = "按流程编码、发布状态筛选流程定义，默认按编码和版本排序。")
    public List<ProcessDefinition> listDefinitions(
            @Parameter(description = "流程定义编码", example = "leave_approval")
            @RequestParam(required = false) String code,
            @Parameter(description = "流程状态：0 草稿，1 已发布", example = "1")
            @RequestParam(required = false) Integer status) {
        return adminService.listDefinitions(code, status);
    }

    @PostMapping
    @Operation(summary = "创建流程定义", description = "创建一个新的审批流程定义，可先保存为草稿。")
    public ResponseEntity<ProcessDefinition> createDefinition(@RequestBody ProcessDefinitionRequest request,
                                                              UriComponentsBuilder uriBuilder) {
        ProcessDefinition definition = adminService.createDefinition(request);
        URI location = uriBuilder.path("/api/v1/process-definitions/{id}")
                .buildAndExpand(definition.getId())
                .toUri();
        return ResponseEntity.created(location).body(definition);
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询流程定义详情")
    public ProcessDefinition getDefinition(
            @Parameter(description = "流程定义 ID", example = "1")
            @PathVariable Long id) {
        return adminService.getDefinition(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新流程定义", description = "更新流程定义基础信息、表单配置和开始节点。")
    public ProcessDefinition updateDefinition(
            @Parameter(description = "流程定义 ID", example = "1")
            @PathVariable Long id,
                                              @RequestBody ProcessDefinitionRequest request) {
        return adminService.updateDefinition(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除流程定义", description = "删除没有流程实例引用的流程定义，并同步删除其节点。")
    public ResponseEntity<Void> deleteDefinition(
            @Parameter(description = "流程定义 ID", example = "1")
            @PathVariable Long id) {
        adminService.deleteDefinition(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/publication")
    @Operation(summary = "发布流程定义", description = "发布流程定义供发起审批使用；发布前会校验开始节点。")
    public ProcessDefinition publishDefinition(
            @Parameter(description = "流程定义 ID", example = "1")
            @PathVariable Long id) {
        return adminService.publishDefinition(id);
    }

    @GetMapping("/{definitionId}/nodes")
    @Operation(summary = "查询流程节点列表", description = "查询某个流程定义下的全部节点。")
    public List<ProcessNode> listNodes(
            @Parameter(description = "流程定义 ID", example = "1")
            @PathVariable Long definitionId) {
        return adminService.listNodes(definitionId);
    }

    @PostMapping("/{definitionId}/nodes")
    @Operation(summary = "创建流程节点", description = "在指定流程定义下创建开始、审批、条件、抄送或结束节点。")
    public ResponseEntity<ProcessNode> createNode(
            @Parameter(description = "流程定义 ID", example = "1")
            @PathVariable Long definitionId,
                                                  @RequestBody ProcessNodeRequest request,
                                                  UriComponentsBuilder uriBuilder) {
        ProcessNode node = adminService.createNode(definitionId, request);
        URI location = uriBuilder.path("/api/v1/process-nodes/{id}")
                .buildAndExpand(node.getId())
                .toUri();
        return ResponseEntity.created(location).body(node);
    }
}
