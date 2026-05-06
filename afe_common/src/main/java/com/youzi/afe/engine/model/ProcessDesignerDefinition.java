package com.youzi.afe.engine.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Schema(description = "流程设计器 JSON 规范")
public class ProcessDesignerDefinition {
    @Schema(description = "流程定义编码", example = "leave_approval")
    private String code;

    @Schema(description = "流程定义名称", example = "请假审批")
    private String name;

    @Schema(description = "流程版本号", example = "1")
    private Integer version;

    @Schema(description = "表单配置")
    private Map<String, Object> formConfig;

    @Schema(description = "节点列表")
    private List<DesignerNode> nodes = new ArrayList<>();

    @Schema(description = "连线列表")
    private List<ProcessEdge> edges = new ArrayList<>();

    @Schema(description = "节点表单权限列表")
    private List<FormPermission> formPermissions = new ArrayList<>();

    @Data
    @Schema(description = "流程设计器节点")
    public static class DesignerNode {
        @Schema(description = "节点编码", example = "manager_approval")
        private String nodeCode;

        @Schema(description = "节点名称", example = "直属主管审批")
        private String nodeName;

        @Schema(description = "节点类型：start、approve、cc、condition、end", example = "approve")
        private String nodeType;

        @Schema(description = "审批人解析类型", example = "fixed")
        private String approverType;

        @Schema(description = "审批人配置")
        private Object approverValue;

        @Schema(description = "节点扩展配置")
        private Map<String, Object> config;
    }
}
