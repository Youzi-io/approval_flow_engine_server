package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "process_definition")
@Data
@Schema(description = "流程定义实体")
public class ProcessDefinition implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "流程定义 ID", example = "1")
    private Long id;

    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    @Schema(description = "Tenant ID", example = "tenant_001")
    private String tenantId;

    @Schema(description = "流程定义编码，同一流程不同版本使用相同编码", example = "leave_approval")
    private String code;

    @Schema(description = "流程定义名称", example = "请假审批")
    private String name;

    @Schema(description = "流程版本号", example = "1")
    private Integer version;

    @Schema(description = "流程状态：0 草稿，1 已发布", example = "1")
    private Integer status;

    @Schema(description = "表单配置 JSON 字符串")
    private String formConfig;

    @Schema(description = "开始节点 ID", example = "1")
    private Long startNodeId;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private Date createdAt;

    @Schema(description = "发布时间")
    private Date publishedAt;

}
