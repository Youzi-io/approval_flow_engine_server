package com.youzi.afe.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "流程定义创建或更新请求")
public class ProcessDefinitionRequest {
    @Schema(description = "流程定义编码，同一流程不同版本使用相同编码", example = "leave_approval")
    private String code;

    @Schema(description = "流程定义名称", example = "请假审批")
    private String name;

    @Schema(description = "流程版本号", example = "1")
    private Integer version;

    @Schema(description = "流程状态：0 草稿，1 已发布", example = "0")
    private Integer status;

    @Schema(description = "表单配置，支持 JSON 对象或 JSON 字符串")
    private Object formConfig;

    @Schema(description = "开始节点 ID；如果不传，发布时可从 nodeType=start 的节点推断")
    private Long startNodeId;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Object getFormConfig() {
        return formConfig;
    }

    public void setFormConfig(Object formConfig) {
        this.formConfig = formConfig;
    }

    public Long getStartNodeId() {
        return startNodeId;
    }

    public void setStartNodeId(Long startNodeId) {
        this.startNodeId = startNodeId;
    }
}
