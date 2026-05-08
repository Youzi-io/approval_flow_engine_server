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

@TableName(value = "process_instance")
@Data
@Schema(description = "流程实例实体")
public class ProcessInstance implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "流程实例 ID", example = "1")
    private Long id;

    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    @Schema(description = "Tenant ID", example = "tenant_001")
    private String tenantId;

    @Schema(description = "流程定义 ID", example = "1")
    private Long definitionId;

    @Schema(description = "流程定义编码", example = "leave_approval")
    private String definitionCode;

    @Schema(description = "业务类型", example = "leave")
    private String businessType;

    @Schema(description = "业务 ID", example = "BIZ202605060001")
    private String businessId;

    @Schema(description = "发起人用户标识", example = "user_001")
    private String initiator;

    @Schema(description = "实例状态：running、approved、rejected 等", example = "running")
    private String status;

    @Schema(description = "当前所在节点 ID 列表 JSON 字符串")
    private String currentNodeIds;

    @Schema(description = "流程变量 JSON 字符串")
    private String variables;

    @Schema(description = "开始时间")
    private Date startTime;

    @Schema(description = "结束时间")
    private Date endTime;
}
