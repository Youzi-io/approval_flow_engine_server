package com.youzi.afe.engine.scheduler;

import com.youzi.afe.engine.ProcessEngine;
import com.youzi.afe.engine.context.ApprovalFlowContext;
import com.youzi.afe.engine.model.TimeoutHandleRequest;
import com.youzi.afe.engine.outbox.ApprovalFlowOutboxService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "afe.scheduler", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ApprovalFlowScheduledJob {
    private final ProcessEngine processEngine;
    private final ApprovalFlowOutboxService outboxService;
    private final boolean timeoutEnabled;
    private final boolean outboxEnabled;
    private final String timeoutAction;
    private final String timeoutOperator;
    private final String timeoutComment;
    private final int outboxBatchSize;

    public ApprovalFlowScheduledJob(ProcessEngine processEngine,
                                    ApprovalFlowOutboxService outboxService,
                                    @Value("${afe.scheduler.timeout.enabled:false}") boolean timeoutEnabled,
                                    @Value("${afe.scheduler.outbox.enabled:true}") boolean outboxEnabled,
                                    @Value("${afe.scheduler.timeout.action:reject}") String timeoutAction,
                                    @Value("${afe.scheduler.timeout.operator:system}") String timeoutOperator,
                                    @Value("${afe.scheduler.timeout.comment:timeout handled by scheduler}")
                                    String timeoutComment,
                                    @Value("${afe.scheduler.outbox.batch-size:50}") int outboxBatchSize) {
        this.processEngine = processEngine;
        this.outboxService = outboxService;
        this.timeoutEnabled = timeoutEnabled;
        this.outboxEnabled = outboxEnabled;
        this.timeoutAction = timeoutAction;
        this.timeoutOperator = timeoutOperator;
        this.timeoutComment = timeoutComment;
        this.outboxBatchSize = outboxBatchSize;
    }

    @Scheduled(fixedDelayString = "${afe.scheduler.timeout.fixed-delay:60000}")
    public void handleTimeoutTasks() {
        if (!timeoutEnabled) {
            return;
        }
        TimeoutHandleRequest request = new TimeoutHandleRequest();
        request.setAction(timeoutAction);
        request.setOperator(timeoutOperator);
        request.setComment(timeoutComment);
        ApprovalFlowContext.ignoreTenant(() -> processEngine.handleTimeoutTasks(request));
    }

    @Scheduled(fixedDelayString = "${afe.scheduler.outbox.fixed-delay:30000}")
    public void dispatchOutbox() {
        if (!outboxEnabled) {
            return;
        }
        outboxService.dispatchNotifications(outboxBatchSize);
        outboxService.dispatchWebhooks(outboxBatchSize);
    }
}
