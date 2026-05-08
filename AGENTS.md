# Approval Flow Engine Server

## Project Overview

This repository is a Spring Boot based approval flow engine and starter. It supports both embedded Maven dependency usage and an optional standalone admin server.

Modules:

- `afe_admin`: application bootstrap module. Contains the Spring Boot main class.
- `afe_engine`: approval flow runtime module. Contains the process engine, node/task/history services, and approver resolvers.
- `afe_mysql`: MySQL persistence module. Contains MyBatis-Plus configuration, mappers, schema SQL, and dev schema initialization.
- `afe_common`: shared module. Contains domain entities, request/response models, enums, exceptions, and support utilities.
- `afe-spring-boot-autoconfigure`: Spring Boot auto-configuration for the engine, mapper scan, and configuration properties.
- `afe-spring-boot-starter`: embedded engine starter for other Spring Boot projects.
- `afe_web`: optional REST API and Swagger/OpenAPI module.
- `afe-spring-boot-starter-web`: web starter for projects that want to expose approval flow REST APIs.

Application entry point:

- `afe_admin/src/main/java/com/youzi/afe/ApprovalFlowApplication.java`

Embedded starter dependency:

```xml
<dependency>
    <groupId>com.youzi.afe</groupId>
    <artifactId>afe-spring-boot-starter</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

Embedded starter with REST APIs and Swagger:

```xml
<dependency>
    <groupId>com.youzi.afe</groupId>
    <artifactId>afe-spring-boot-starter-web</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

Starter configuration:

```yaml
afe:
  enabled: true
  web:
    enabled: true
  schema:
    auto-init: false
  tenant:
    enabled: true
    required: true
    default-tenant-id:
  outbox:
    enabled: true
  scheduler:
    enabled: true
```

Default development settings:

- Active profile: `dev`
- HTTP port: `8000`
- Database URL: `jdbc:mysql://127.0.0.1:3306/afe`
- Dev schema initialization: `afe.schema.auto-init=true`
- Config files:
  - `afe_admin/src/main/resources/application.yml`
  - `afe_admin/src/main/resources/application-dev.yml`
  - `afe_admin/src/main/resources/application-pro.yml`

## Tech Stack

- Java 21 for local runtime.
- Maven compile logs currently show `release 17`.
- Spring Boot `4.0.5`
- MyBatis-Plus `3.5.16`
- MySQL Connector/J
- Druid datasource
- Lombok
- Jackson Databind

Spring Boot 4 does not fully wire the current MyBatis-Plus Boot 3 starter in this project, so the project has an explicit configuration class:

- `afe_mysql/src/main/java/com/youzi/afe/mysql/config/MybatisPlusConfiguration.java`

It registers:

- `SqlSessionFactory`
- `SqlSessionTemplate`
- `MybatisPlusInterceptor`
- `OptimisticLockerInnerInterceptor`
- `ApprovalFlowTenantSqlInterceptor`
- `ApprovalFlowMetaObjectHandler`

## Build And Verification

Preferred command:

```bash
./mvnw test
```

In the current Windows PowerShell sandbox, `mvnw.cmd` may fail because of wrapper script behavior. Previous successful verification used the already downloaded Maven distribution and pointed Java user home to the project directory:

```powershell
$env:JAVA_TOOL_OPTIONS='-Duser.home=D:\code\project\ApprovalFlowEngine\approval_flow_engine_server'
& "$HOME\.m2\wrapper\dists\apache-maven-3.9.14-bin\1cb7fhup6b5n3bed6kckbrnspv\apache-maven-3.9.14\bin\mvn.cmd" test
```

Latest verification result: `BUILD SUCCESS`.

The project-local `.m2/` directory is a build cache and is ignored by `.gitignore`. Do not commit it.

## Approval Flow Engine

Main API:

- `afe_engine/src/main/java/com/youzi/afe/engine/ProcessEngine.java`
- `afe_engine/src/main/java/com/youzi/afe/engine/DefaultProcessEngine.java`

REST API:

- `POST /api/v1/process-definitions`: create a process definition.
- `GET /api/v1/process-definitions`: list process definitions, filterable by `code` and `status`.
- `GET /api/v1/process-definitions/{id}`: get a process definition.
- `PUT /api/v1/process-definitions/{id}`: update a process definition.
- `DELETE /api/v1/process-definitions/{id}`: delete a process definition with no process instances.
- `POST /api/v1/process-definitions/{id}/publication`: publish a process definition.
- `GET /api/v1/process-definitions/{definitionId}/nodes`: list nodes in a process definition.
- `POST /api/v1/process-definitions/{definitionId}/nodes`: create a node in a process definition.
- `GET /api/v1/process-nodes/{id}`: get a process node.
- `PUT /api/v1/process-nodes/{id}`: update a process node.
- `DELETE /api/v1/process-nodes/{id}`: delete a node with no tasks.
- `POST /api/v1/process-instances`: start a process instance.
- `GET /api/v1/process-instances`: list process instances.
- `GET /api/v1/process-instances/{id}`: get a process instance.
- `GET /api/v1/process-instances/{id}/tasks`: list current pending tasks for an instance.
- `GET /api/v1/process-instances/{id}/executions`: list execution history for an instance.
- `GET /api/v1/process-instances/{id}/audit-logs`: list operation audit logs for an instance.
- `GET /api/v1/process-instances/{id}/graph`: get process graph with current node highlights.
- `POST /api/v1/process-instances/{id}/withdrawal`: withdraw a running process instance.
- `POST /api/v1/process-instances/{id}/suspension`: suspend a running process instance.
- `POST /api/v1/process-instances/{id}/resumption`: resume a suspended process instance.
- `POST /api/v1/process-instances/{id}/termination`: terminate a process instance.
- `POST /api/v1/process-instances/{id}/migration`: migrate an instance to another published process definition.
- `GET /api/v1/process-tasks`: list tasks, filterable by `instanceId`, `assignee`, and `status`.
- `GET /api/v1/process-tasks/{id}`: get a task.
- `POST /api/v1/process-tasks/{id}/completion`: complete a task.
- `POST /api/v1/process-tasks/{id}/rejection`: reject a task.
- `POST /api/v1/process-tasks/{id}/transfer`: transfer a task to another assignee.
- `POST /api/v1/process-tasks/{id}/delegation`: delegate a task to another assignee.
- `POST /api/v1/process-tasks/{id}/add-sign`: add approval tasks.
- `POST /api/v1/process-tasks/{id}/remove-sign`: cancel an add-sign task.
- `POST /api/v1/process-tasks/{id}/urge`: urge an assignee to handle a task.
- `POST /api/v1/process-tasks/timeout-handling`: auto-handle expired pending tasks.

OpenAPI / Swagger:

- Swagger UI: `http://localhost:8000/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8000/v3/api-docs`
- OpenAPI config: `afe_admin/src/main/java/com/youzi/afe/admin/config/OpenApiConfiguration.java`

Supported operations:

- `startProcess`: start a process instance.
- `completeTask`: approve and complete a task.
- `rejectTask`: reject a task and move the process back.
- `getCurrentTasks`: list pending tasks for a process instance.
- `withdrawProcess`, `transferTask`, `delegateTask`, `addSignTasks`, `removeSignTask`, `urgeTask`.
- `handleTimeoutTasks`, `suspendProcess`, `resumeProcess`, `terminateProcess`, `migrateProcessVersion`.
- `getProcessGraph`: returns process definition, nodes, current node ids, and current tasks.

Extension SPIs:

- `ApprovalFlowNotificationSender`: integrate email, SMS, WeCom, DingTalk, Feishu, or in-app messages.
- `ApprovalFlowWebhookPublisher`: publish business callbacks on process/task events.
- `ApprovalFlowNotificationChannel`: dispatch notification outbox rows to concrete channels.
- `ApprovalFlowWebhookClient`: dispatch webhook outbox rows to concrete business callbacks.
- `ApprovalFlowDataPermissionEvaluator`: plug in tenant, user, and data permission rules.

Designer and form permission model:

- `ProcessDesignerDefinition`: JSON contract for a process designer.
- `FormPermission`: per-node visible/editable/required field configuration.

Core services:

- `NodeResolver`: resolves next nodes and recursively skips condition nodes.
- `TaskManager`: creates tasks, completes tasks, rejects tasks, handles multi-instance tasks, and applies optimistic locking.
- `ProcessHistory`: appends execution history rows.
- `ConditionEvaluator`: evaluates Spring Expression conditions.
- `JsonSupport`: central JSON serialization and deserialization helper.

Approver resolver strategies:

- `fixed`: reads fixed approvers from node config.
- `self_choose`: reads selected approvers from process variables.
- `role`: reads role users from config or variables.
- `superior`: reads initiator supervisor from variables.

Multi-instance support:

- `parallel`: all child tasks must be approved before the flow continues.
- `sequential`: child tasks are created one by one in approver order.
- `or`: any approved child task continues the flow and cancels other pending child tasks.

## Database Model

Domain entities:

- `afe_common/src/main/java/com/youzi/afe/mysql/domain`

Mappers:

- `afe_mysql/src/main/java/com/youzi/afe/mysql/mapper`

Schema:

- `afe_mysql/src/main/resources/sql/approval_flow_schema.sql`

Schema initialization:

- `afe_mysql/src/main/java/com/youzi/afe/mysql/config/ApprovalFlowSchemaInitializer.java`
- Runs only when the `dev` profile is active and `afe.schema.auto-init=true`.
- Skips automatically when the `pro` profile is active.
- Checks for the approval flow tables first, and only executes the schema SQL when at least one required table is missing.
- Also checks and adds missing `tenant_id` columns on old dev schemas.

Core tables:

- `process_definition`: process definition.
- `process_node`: process node definition.
- `process_instance`: running or completed process instance.
- `process_task`: task instance.
- `process_execution`: execution history.
- `process_audit_log`: operation audit log.
- `process_notification_outbox`: notification outbox.
- `process_webhook_outbox`: webhook outbox.

Before running the application against a production MySQL database, execute the schema script in the target `afe` database.

## Implementation Conventions

- JSON columns are mapped as Java `String` fields for now. This avoids early TypeHandler complexity.
- Process definitions are versioned by `code + version`.
- New process instances use the latest published definition where `status = 1`.
- Running instances keep using their original `definition_id`.
- Task status updates use MyBatis-Plus `@Version` optimistic locking.
- Condition expressions use direct variable names, for example `amount > 1000`.
- Multi-instance parent tasks use `task_type = multi_parent`.
- Multi-instance child tasks are linked with `parent_task_id`.
- All approval-flow tables carry `tenant_id`; MyBatis SQL is rewritten to enforce tenant isolation unless the engine explicitly uses a system tenant-bypass block for scheduled cross-tenant scans.
- Web requests populate `ApprovalFlowContext` from `X-Afe-Tenant-Id`, `X-Afe-Operator`, and `X-Request-Id`.
- Engine operations append `process_execution` and `process_audit_log`; notification and webhook events are written to outbox tables and dispatched by scheduled jobs.

## Current Notes

- `application-dev.yml` has garbled Chinese comments, but the config keys are still usable.
- Root `pom.xml` has `java.version = 17`; Maven currently compiles with `release 17`.
- Current tests cover JSON concurrent access, designer JSON model, tenant SQL rewriting, optimistic concurrent task approval, and auto-configuration backoff.
- The real MySQL schema integration test is opt-in with `-Dafe.integration.mysql.enabled=true`.
- Concrete mail, SMS, WeCom, DingTalk, Feishu, and business Webhook clients are intentionally SPI-first; business systems provide concrete channel/client implementations.
