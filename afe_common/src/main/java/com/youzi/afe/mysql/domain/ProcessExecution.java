package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "process_execution")
@Data
@Schema(description = "流程执行历史实体")
public class ProcessExecution implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "执行历史 ID", example = "1")
    private Long id;

    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    @Schema(description = "Tenant ID", example = "tenant_001")
    private String tenantId;

    @Schema(description = "流程实例 ID", example = "1")
    private Long instanceId;

    @Schema(description = "关联审批任务 ID", example = "1")
    private Long taskId;

    @Schema(description = "执行动作：start、complete、reject 等", example = "complete")
    private String action;

    @Schema(description = "操作人用户标识", example = "user_001")
    private String operator;

    @Schema(description = "来源节点 ID", example = "1")
    private Long fromNodeId;

    @Schema(description = "目标节点 ID", example = "2")
    private Long toNodeId;

    @Schema(description = "执行备注或审批意见", example = "同意")
    private String comment;

    @Schema(description = "流程变量快照 JSON 字符串")
    private String variablesSnapshot;

    @Schema(description = "创建时间")
    private Date createTime;
}
