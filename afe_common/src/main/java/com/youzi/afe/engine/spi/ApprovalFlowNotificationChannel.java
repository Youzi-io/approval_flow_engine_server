package com.youzi.afe.engine.spi;

import com.youzi.afe.mysql.domain.ProcessNotificationOutbox;

public interface ApprovalFlowNotificationChannel {
    boolean send(ProcessNotificationOutbox notification);
}
