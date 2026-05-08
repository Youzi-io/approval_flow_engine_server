package com.youzi.afe.mysql.domain;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@TableName(value = "process_task")
@Data
@Schema(description = "审批任务实体")
public class ProcessTask implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "审批任务 ID", example = "1")
    private Long id;

    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    @Schema(description = "Tenant ID", example = "tenant_001")
    private String tenantId;

    @Schema(description = "流程实例 ID", example = "1")
    private Long instanceId;

    @Schema(description = "流程节点 ID", example = "2")
    private Long nodeId;

    @Schema(description = "流程节点名称", example = "直属主管审批")
    private String nodeName;

    @Schema(description = "任务类型：normal 普通任务，multi_parent 多人审批父任务", example = "normal")
    private String taskType;

    @Schema(description = "父任务 ID，多人审批子任务会记录父任务", example = "10")
    private Long parentTaskId;

    @Schema(description = "当前审批人用户标识", example = "user_001")
    private String assignee;

    @Schema(description = "候选或参与审批人列表 JSON 字符串")
    private String assigneeList;

    @Schema(description = "任务状态：pending、approved、rejected、canceled 等", example = "pending")
    private String status;

    @Schema(description = "任务过期时间")
    private Date expireTime;

    @Schema(description = "任务认领时间")
    private Date claimTime;

    @Schema(description = "任务完成时间")
    private Date completeTime;

    @Schema(description = "审批意见", example = "同意")
    private String comment;

    @Version
    @Schema(description = "乐观锁版本号", example = "0")
    private Integer version;
}
