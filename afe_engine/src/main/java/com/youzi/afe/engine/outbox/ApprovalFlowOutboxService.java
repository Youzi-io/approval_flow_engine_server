package com.youzi.afe.engine.outbox;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.youzi.afe.engine.context.ApprovalFlowContext;
import com.youzi.afe.engine.enums.ExecutionAction;
import com.youzi.afe.engine.spi.ApprovalFlowNotificationChannel;
import com.youzi.afe.engine.spi.ApprovalFlowWebhookClient;
import com.youzi.afe.engine.support.JsonSupport;
import com.youzi.afe.mysql.domain.ProcessInstance;
import com.youzi.afe.mysql.domain.ProcessNotificationOutbox;
import com.youzi.afe.mysql.domain.ProcessTask;
import com.youzi.afe.mysql.domain.ProcessWebhookOutbox;
import com.youzi.afe.mysql.mapper.ProcessNotificationOutboxMapper;
import com.youzi.afe.mysql.mapper.ProcessWebhookOutboxMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ApprovalFlowOutboxService {
    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_SENDING = "sending";
    private static final String STATUS_SENT = "sent";
    private static final String STATUS_FAILED = "failed";

    private final ProcessNotificationOutboxMapper notificationOutboxMapper;
    private final ProcessWebhookOutboxMapper webhookOutboxMapper;
    private final JsonSupport jsonSupport;
    private final List<ApprovalFlowNotificationChannel> notificationChannels;
    private final List<ApprovalFlowWebhookClient> webhookClients;
    private final int retryDelaySeconds;

    public ApprovalFlowOutboxService(ProcessNotificationOutboxMapper notificationOutboxMapper,
                                     ProcessWebhookOutboxMapper webhookOutboxMapper,
                                     JsonSupport jsonSupport,
                                     List<ApprovalFlowNotificationChannel> notificationChannels,
                                     List<ApprovalFlowWebhookClient> webhookClients,
                                     @Value("${afe.outbox.retry-delay-seconds:60}") int retryDelaySeconds) {
        this.notificationOutboxMapper = notificationOutboxMapper;
        this.webhookOutboxMapper = webhookOutboxMapper;
        this.jsonSupport = jsonSupport;
        this.notificationChannels = notificationChannels;
        this.webhookClients = webhookClients;
        this.retryDelaySeconds = retryDelaySeconds;
    }

    public void enqueueTaskUrged(ProcessTask task, String operator, String message) {
        ProcessNotificationOutbox outbox = new ProcessNotificationOutbox();
        outbox.setEventType("task_urged");
        outbox.setChannel("all");
        outbox.setStatus(STATUS_PENDING);
        outbox.setPayload(jsonSupport.toJson(notificationPayload(task, operator, message)));
        outbox.setRetryCount(0);
        outbox.setCreatedAt(new Date());
        outbox.setUpdatedAt(new Date());
        notificationOutboxMapper.insert(outbox);
    }

    public void enqueueWebhook(ExecutionAction action, ProcessInstance instance, ProcessTask task, String operator,
                               String comment) {
        ProcessWebhookOutbox outbox = new ProcessWebhookOutbox();
        outbox.setEventType(action.value());
        outbox.setStatus(STATUS_PENDING);
        outbox.setPayload(jsonSupport.toJson(webhookPayload(action, instance, task, operator, comment)));
        outbox.setRetryCount(0);
        outbox.setCreatedAt(new Date());
        outbox.setUpdatedAt(new Date());
        webhookOutboxMapper.insert(outbox);
    }

    public int dispatchNotifications(int limit) {
        List<ProcessNotificationOutbox> outboxes = pendingNotifications(limit);
        int sent = 0;
        for (ProcessNotificationOutbox outbox : outboxes) {
            if (dispatchNotification(outbox)) {
                sent++;
            }
        }
        return sent;
    }

    public int dispatchWebhooks(int limit) {
        List<ProcessWebhookOutbox> outboxes = pendingWebhooks(limit);
        int sent = 0;
        for (ProcessWebhookOutbox outbox : outboxes) {
            if (dispatchWebhook(outbox)) {
                sent++;
            }
        }
        return sent;
    }

    private boolean dispatchNotification(ProcessNotificationOutbox outbox) {
        String previousTenant = ApprovalFlowContext.getTenantId();
        ApprovalFlowContext.setTenantId(outbox.getTenantId());
        try {
            if (!markNotificationSending(outbox)) {
                return false;
            }
            for (ApprovalFlowNotificationChannel channel : notificationChannels) {
                if (!channel.send(outbox)) {
                    markNotificationFailed(outbox, "Notification channel returned false");
                    return false;
                }
            }
            markNotificationSent(outbox);
            return true;
        } catch (Exception e) {
            markNotificationFailed(outbox, e.getMessage());
            return false;
        } finally {
            ApprovalFlowContext.setTenantId(previousTenant);
        }
    }

    private boolean dispatchWebhook(ProcessWebhookOutbox outbox) {
        String previousTenant = ApprovalFlowContext.getTenantId();
        ApprovalFlowContext.setTenantId(outbox.getTenantId());
        try {
            if (!markWebhookSending(outbox)) {
                return false;
            }
            for (ApprovalFlowWebhookClient client : webhookClients) {
                if (!client.publish(outbox)) {
                    markWebhookFailed(outbox, "Webhook client returned false");
                    return false;
                }
            }
            markWebhookSent(outbox);
            return true;
        } catch (Exception e) {
            markWebhookFailed(outbox, e.getMessage());
            return false;
        } finally {
            ApprovalFlowContext.setTenantId(previousTenant);
        }
    }

    private List<ProcessNotificationOutbox> pendingNotifications(int limit) {
        Date now = new Date();
        return ApprovalFlowContext.ignoreTenant(() -> notificationOutboxMapper.selectList(
                new LambdaQueryWrapper<ProcessNotificationOutbox>()
                        .in(ProcessNotificationOutbox::getStatus, STATUS_PENDING, STATUS_FAILED)
                        .and(wrapper -> wrapper.isNull(ProcessNotificationOutbox::getNextRetryTime)
                                .or()
                                .le(ProcessNotificationOutbox::getNextRetryTime, now))
                        .orderByAsc(ProcessNotificationOutbox::getNextRetryTime)
                        .orderByAsc(ProcessNotificationOutbox::getId)
                        .last("limit " + Math.max(1, limit))));
    }

    private List<ProcessWebhookOutbox> pendingWebhooks(int limit) {
        Date now = new Date();
        return ApprovalFlowContext.ignoreTenant(() -> webhookOutboxMapper.selectList(
                new LambdaQueryWrapper<ProcessWebhookOutbox>()
                        .in(ProcessWebhookOutbox::getStatus, STATUS_PENDING, STATUS_FAILED)
                        .and(wrapper -> wrapper.isNull(ProcessWebhookOutbox::getNextRetryTime)
                                .or()
                                .le(ProcessWebhookOutbox::getNextRetryTime, now))
                        .orderByAsc(ProcessWebhookOutbox::getNextRetryTime)
                        .orderByAsc(ProcessWebhookOutbox::getId)
                        .last("limit " + Math.max(1, limit))));
    }

    private boolean markNotificationSending(ProcessNotificationOutbox outbox) {
        return notificationOutboxMapper.update(null, new LambdaUpdateWrapper<ProcessNotificationOutbox>()
                .eq(ProcessNotificationOutbox::getId, outbox.getId())
                .in(ProcessNotificationOutbox::getStatus, STATUS_PENDING, STATUS_FAILED)
                .set(ProcessNotificationOutbox::getStatus, STATUS_SENDING)
                .set(ProcessNotificationOutbox::getUpdatedAt, new Date())) == 1;
    }

    private boolean markWebhookSending(ProcessWebhookOutbox outbox) {
        return webhookOutboxMapper.update(null, new LambdaUpdateWrapper<ProcessWebhookOutbox>()
                .eq(ProcessWebhookOutbox::getId, outbox.getId())
                .in(ProcessWebhookOutbox::getStatus, STATUS_PENDING, STATUS_FAILED)
                .set(ProcessWebhookOutbox::getStatus, STATUS_SENDING)
                .set(ProcessWebhookOutbox::getUpdatedAt, new Date())) == 1;
    }

    private void markNotificationSent(ProcessNotificationOutbox outbox) {
        notificationOutboxMapper.update(null, new LambdaUpdateWrapper<ProcessNotificationOutbox>()
                .eq(ProcessNotificationOutbox::getId, outbox.getId())
                .set(ProcessNotificationOutbox::getStatus, STATUS_SENT)
                .set(ProcessNotificationOutbox::getUpdatedAt, new Date())
                .set(ProcessNotificationOutbox::getSentAt, new Date())
                .set(ProcessNotificationOutbox::getLastError, null));
    }

    private void markWebhookSent(ProcessWebhookOutbox outbox) {
        webhookOutboxMapper.update(null, new LambdaUpdateWrapper<ProcessWebhookOutbox>()
                .eq(ProcessWebhookOutbox::getId, outbox.getId())
                .set(ProcessWebhookOutbox::getStatus, STATUS_SENT)
                .set(ProcessWebhookOutbox::getUpdatedAt, new Date())
                .set(ProcessWebhookOutbox::getSentAt, new Date())
                .set(ProcessWebhookOutbox::getLastError, null));
    }

    private void markNotificationFailed(ProcessNotificationOutbox outbox, String error) {
        notificationOutboxMapper.update(null, new LambdaUpdateWrapper<ProcessNotificationOutbox>()
                .eq(ProcessNotificationOutbox::getId, outbox.getId())
                .set(ProcessNotificationOutbox::getStatus, STATUS_FAILED)
                .set(ProcessNotificationOutbox::getRetryCount, nextRetryCount(outbox.getRetryCount()))
                .set(ProcessNotificationOutbox::getNextRetryTime, nextRetryTime())
                .set(ProcessNotificationOutbox::getUpdatedAt, new Date())
                .set(ProcessNotificationOutbox::getLastError, error));
    }

    private void markWebhookFailed(ProcessWebhookOutbox outbox, String error) {
        webhookOutboxMapper.update(null, new LambdaUpdateWrapper<ProcessWebhookOutbox>()
                .eq(ProcessWebhookOutbox::getId, outbox.getId())
                .set(ProcessWebhookOutbox::getStatus, STATUS_FAILED)
                .set(ProcessWebhookOutbox::getRetryCount, nextRetryCount(outbox.getRetryCount()))
                .set(ProcessWebhookOutbox::getNextRetryTime, nextRetryTime())
                .set(ProcessWebhookOutbox::getUpdatedAt, new Date())
                .set(ProcessWebhookOutbox::getLastError, error));
    }

    private Integer nextRetryCount(Integer retryCount) {
        return retryCount == null ? 1 : retryCount + 1;
    }

    private Date nextRetryTime() {
        return new Date(System.currentTimeMillis() + Math.max(1, retryDelaySeconds) * 1000L);
    }

    private Map<String, Object> notificationPayload(ProcessTask task, String operator, String message) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("taskId", task.getId());
        payload.put("instanceId", task.getInstanceId());
        payload.put("nodeId", task.getNodeId());
        payload.put("nodeName", task.getNodeName());
        payload.put("assignee", task.getAssignee());
        payload.put("operator", operator);
        payload.put("message", message);
        payload.put("requestId", ApprovalFlowContext.getRequestId());
        return payload;
    }

    private Map<String, Object> webhookPayload(ExecutionAction action, ProcessInstance instance, ProcessTask task,
                                               String operator, String comment) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("action", action.value());
        payload.put("instanceId", instance.getId());
        payload.put("definitionCode", instance.getDefinitionCode());
        payload.put("businessType", instance.getBusinessType());
        payload.put("businessId", instance.getBusinessId());
        payload.put("status", instance.getStatus());
        payload.put("taskId", task == null ? null : task.getId());
        payload.put("operator", operator);
        payload.put("comment", comment);
        payload.put("requestId", ApprovalFlowContext.getRequestId());
        return payload;
    }
}
