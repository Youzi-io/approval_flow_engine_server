package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@TableName(value = "process_node")
@Data
@Schema(description = "流程节点实体")
public class ProcessNode implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "流程节点 ID", example = "1")
    private Long id;

    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    @Schema(description = "Tenant ID", example = "tenant_001")
    private String tenantId;

    @Schema(description = "所属流程定义 ID", example = "1")
    private Long definitionId;

    @Schema(description = "节点编码", example = "manager_approval")
    private String nodeCode;

    @Schema(description = "节点名称", example = "直属主管审批")
    private String nodeName;

    @Schema(description = "节点类型：start、approve、cc、condition、end", example = "approve")
    private String nodeType;

    @Schema(description = "审批人解析类型：fixed、role、superior、self_choose", example = "fixed")
    private String approverType;

    @Schema(description = "审批人配置 JSON 字符串", example = "[\"user_001\"]")
    private String approverValue;

    @Schema(description = "多人审批模式：parallel、sequential、or", example = "parallel")
    private String multiInstance;

    @Schema(description = "条件表达式", example = "amount > 1000")
    private String conditionExpression;

    @Schema(description = "出边配置 JSON 字符串")
    private String outgoingEdges;

    @Schema(description = "任务处理时限，单位小时", example = "24")
    private Integer timeLimit;

    @Schema(description = "节点排序值", example = "10")
    private Integer sort;
}
