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

@TableName(value = "process_audit_log")
@Data
@Schema(description = "Approval flow operation audit log")
public class ProcessAuditLog implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "Audit log ID", example = "1")
    private Long id;

    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    @Schema(description = "Tenant ID", example = "tenant_001")
    private String tenantId;

    @Schema(description = "Process instance ID", example = "1")
    private Long instanceId;

    @Schema(description = "Process task ID", example = "1")
    private Long taskId;

    @Schema(description = "Operation action", example = "complete")
    private String action;

    @Schema(description = "Operator user ID", example = "user_001")
    private String operator;

    @Schema(description = "Resource type", example = "process_task")
    private String resourceType;

    @Schema(description = "Resource ID", example = "1")
    private String resourceId;

    @Schema(description = "Request trace ID", example = "req-001")
    private String requestId;

    @Schema(description = "Client IP", example = "127.0.0.1")
    private String clientIp;

    @Schema(description = "Operation comment")
    private String comment;

    @Schema(description = "Audit detail JSON")
    private String detail;

    @Schema(description = "Create time")
    private Date createTime;
}
