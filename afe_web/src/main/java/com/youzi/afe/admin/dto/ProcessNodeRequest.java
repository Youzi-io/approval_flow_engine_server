package com.youzi.afe.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "流程节点创建或更新请求")
public class ProcessNodeRequest {
    @Schema(description = "节点编码，在同一个流程定义内唯一", example = "manager_approval")
    private String nodeCode;

    @Schema(description = "节点名称", example = "直属主管审批")
    private String nodeName;

    @Schema(description = "节点类型：start 开始、approve 审批、cc 抄送、condition 条件、end 结束", example = "approve")
    private String nodeType;

    @Schema(description = "审批人解析类型：fixed 固定审批人、role 角色、superior 上级、self_choose 发起人自选", example = "fixed")
    private String approverType;

    @Schema(description = "审批人配置，支持 JSON 对象、数组或 JSON 字符串", example = "[\"user_001\",\"user_002\"]")
    private Object approverValue;

    @Schema(description = "多人审批模式：parallel 并行会签、sequential 顺序会签、or 或签", example = "parallel")
    private String multiInstance;

    @Schema(description = "条件节点表达式，使用流程变量计算", example = "amount > 1000")
    private String conditionExpression;

    @Schema(description = "出边配置，支持 JSON 对象、数组或 JSON 字符串", example = "[{\"targetNodeId\":2,\"condition\":\"amount > 1000\"}]")
    private Object outgoingEdges;

    @Schema(description = "任务处理时限，单位小时", example = "24")
    private Integer timeLimit;

    @Schema(description = "节点排序值", example = "10")
    private Integer sort;

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public String getApproverType() {
        return approverType;
    }

    public void setApproverType(String approverType) {
        this.approverType = approverType;
    }

    public Object getApproverValue() {
        return approverValue;
    }

    public void setApproverValue(Object approverValue) {
        this.approverValue = approverValue;
    }

    public String getMultiInstance() {
        return multiInstance;
    }

    public void setMultiInstance(String multiInstance) {
        this.multiInstance = multiInstance;
    }

    public String getConditionExpression() {
        return conditionExpression;
    }

    public void setConditionExpression(String conditionExpression) {
        this.conditionExpression = conditionExpression;
    }

    public Object getOutgoingEdges() {
        return outgoingEdges;
    }

    public void setOutgoingEdges(Object outgoingEdges) {
        this.outgoingEdges = outgoingEdges;
    }

    public Integer getTimeLimit() {
        return timeLimit;
    }

    public void setTimeLimit(Integer timeLimit) {
        this.timeLimit = timeLimit;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }
}
