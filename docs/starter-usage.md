# Approval Flow Engine Starter 使用文档

本文面向需要把审批流引擎作为 Maven starter 引入的业务系统。

## 1. Maven 引入

只使用核心引擎和 MySQL 持久化：

```xml
<dependency>
    <groupId>com.youzi.afe</groupId>
    <artifactId>afe-spring-boot-starter</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

同时启用内置 REST API 和 Swagger：

```xml
<dependency>
    <groupId>com.youzi.afe</groupId>
    <artifactId>afe-spring-boot-starter-web</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

## 2. 最小配置

```yaml
afe:
  enabled: true
  web:
    enabled: true
  tenant:
    enabled: true
    required: true
    default-tenant-id:
  schema:
    auto-init: false
  outbox:
    enabled: true
  scheduler:
    enabled: true
    timeout:
      enabled: false
    outbox:
      enabled: true

spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://127.0.0.1:3306/afe
    username: root
    password: root
```

生产环境建议：

- `afe.schema.auto-init=false`，提前执行 `afe_mysql/src/main/resources/sql/approval_flow_schema.sql`。
- `afe.tenant.required=true`，并清空 `afe.tenant.default-tenant-id`。
- 所有 Web API 请求携带 `X-Afe-Tenant-Id`。
- 如果使用内置 Web API 做数据权限控制，携带 `X-Afe-Operator`。

## 3. 多租户隔离

所有核心表、审计表、通知 outbox、Webhook outbox 都包含 `tenant_id` 字段。

Web starter 会从请求头读取：

- `X-Afe-Tenant-Id`：租户 ID。
- `X-Afe-Operator`：当前操作人。
- `X-Request-Id`：请求追踪 ID；未传时自动生成。

非 Web 场景可手动设置上下文：

```java
ApprovalFlowContext.setTenantId("tenant_001");
ApprovalFlowContext.setOperator("user_001");
try {
    processEngine.startProcess(request);
} finally {
    ApprovalFlowContext.clear();
}
```

MyBatis 层会自动给审批流表的查询、更新、删除 SQL 增加 `tenant_id` 条件；插入时自动填充 `tenant_id`。

## 4. 数据权限

业务系统可以实现 `ApprovalFlowDataPermissionEvaluator`：

```java
@Component
public class MyDataPermissionEvaluator implements ApprovalFlowDataPermissionEvaluator {
    @Override
    public boolean canReadInstance(String operator, ProcessInstance instance) {
        return operator != null;
    }

    @Override
    public boolean canOperateTask(String operator, ProcessTask task) {
        return operator != null && operator.equals(task.getAssignee());
    }
}
```

内置 Web API 会在实例、任务读取时调用读取权限；任务审批、转交、委托、加签等操作会校验任务操作权限。

## 5. 审计日志

引擎操作会同时写入：

- `process_execution`：流程执行历史。
- `process_audit_log`：操作审计日志，包含操作人、请求 ID、客户端 IP、资源类型和详细 JSON。

内置 API：

```http
GET /api/v1/process-instances/{id}/audit-logs
```

## 6. 通知和 Webhook Outbox

催办通知和业务回调不会只依赖同步调用，而是先写入 outbox：

- `process_notification_outbox`
- `process_webhook_outbox`

定时任务会按批次分发 outbox，失败时记录 `last_error`、递增 `retry_count`，并写入 `next_retry_time`。

业务系统实现通知发送：

```java
@Component
public class DingTalkNotificationChannel implements ApprovalFlowNotificationChannel {
    @Override
    public boolean send(ProcessNotificationOutbox notification) {
        // 调用钉钉、企微、飞书、邮件或短信网关
        return true;
    }
}
```

业务系统实现 Webhook 投递：

```java
@Component
public class BusinessWebhookClient implements ApprovalFlowWebhookClient {
    @Override
    public boolean publish(ProcessWebhookOutbox webhook) {
        // 调用业务系统回调地址
        return true;
    }
}
```

## 7. 定时任务

```yaml
afe:
  scheduler:
    enabled: true
    timeout:
      enabled: true
      action: reject
      operator: system
      fixed-delay: 60000
    outbox:
      enabled: true
      fixed-delay: 30000
      batch-size: 50
```

说明：

- `timeout.enabled=true` 后会扫描已过期的待办任务。
- `timeout.action=reject` 表示超时自动驳回；`complete` 表示超时自动通过。
- outbox 定时任务默认开启。

## 8. 测试

普通编译和单元测试：

```bash
./mvnw test
```

真实 MySQL 集成测试默认跳过。需要手动打开：

```bash
./mvnw -pl afe_mysql test \
  -Dafe.integration.mysql.enabled=true \
  -Dafe.integration.mysql.url=jdbc:mysql://127.0.0.1:3306/afe_test \
  -Dafe.integration.mysql.username=root \
  -Dafe.integration.mysql.password=root
```

并发审批测试位于 `afe_engine`，会验证同一个待办任务被并发审批时只有一个请求能通过乐观锁更新。
