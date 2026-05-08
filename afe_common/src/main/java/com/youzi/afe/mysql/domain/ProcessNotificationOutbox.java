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

@TableName(value = "process_notification_outbox")
@Data
@Schema(description = "Approval flow notification outbox")
public class ProcessNotificationOutbox implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "Outbox ID", example = "1")
    private Long id;

    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    @Schema(description = "Tenant ID", example = "tenant_001")
    private String tenantId;

    @Schema(description = "Notification event type", example = "task_urged")
    private String eventType;

    @Schema(description = "Notification channel", example = "all")
    private String channel;

    @Schema(description = "Outbox status", example = "pending")
    private String status;

    @Schema(description = "Payload JSON")
    private String payload;

    @Schema(description = "Retry count", example = "0")
    private Integer retryCount;

    @Schema(description = "Next retry time")
    private Date nextRetryTime;

    @Schema(description = "Last error message")
    private String lastError;

    @Schema(description = "Create time")
    private Date createdAt;

    @Schema(description = "Update time")
    private Date updatedAt;

    @Schema(description = "Sent time")
    private Date sentAt;
}
