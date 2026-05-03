# Approval Flow Engine Server

## Project Overview

This repository is a Spring Boot based approval flow engine server. It uses a Maven multi-module layout.

Modules:

- `afe_admin`: application bootstrap module. Contains the Spring Boot main class.
- `afe_common`: shared module. Contains domain models, MyBatis-Plus mappers, engine services, and SQL schema.

Application entry point:

- `afe_admin/src/main/java/com/youzi/afe/ApprovalFlowApplication.java`

Default development settings:

- Active profile: `dev`
- HTTP port: `8000`
- Database URL: `jdbc:mysql://127.0.0.1:3306/afe`
- Config files:
  - `afe_admin/src/main/resources/application.yml`
  - `afe_admin/src/main/resources/application-dev.yml`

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

- `afe_common/src/main/java/com/youzi/afe/mysql/config/MybatisPlusConfiguration.java`

It registers:

- `SqlSessionFactory`
- `SqlSessionTemplate`
- `MybatisPlusInterceptor`
- `OptimisticLockerInnerInterceptor`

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

- `afe_common/src/main/java/com/youzi/afe/engine/ProcessEngine.java`
- `afe_common/src/main/java/com/youzi/afe/engine/DefaultProcessEngine.java`

Supported operations:

- `startProcess`: start a process instance.
- `completeTask`: approve and complete a task.
- `rejectTask`: reject a task and move the process back.
- `getCurrentTasks`: list pending tasks for a process instance.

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

- `afe_common/src/main/java/com/youzi/afe/mysql/mapper`

Schema:

- `afe_common/src/main/resources/sql/approval_flow_schema.sql`

Core tables:

- `process_definition`: process definition.
- `process_node`: process node definition.
- `process_instance`: running or completed process instance.
- `process_task`: task instance.
- `process_execution`: execution history.

Before running the application against MySQL, execute the schema script in the target `afe` database.

## Implementation Conventions

- JSON columns are mapped as Java `String` fields for now. This avoids early TypeHandler complexity.
- Process definitions are versioned by `code + version`.
- New process instances use the latest published definition where `status = 1`.
- Running instances keep using their original `definition_id`.
- Task status updates use MyBatis-Plus `@Version` optimistic locking.
- Condition expressions use direct variable names, for example `amount > 1000`.
- Multi-instance parent tasks use `task_type = multi_parent`.
- Multi-instance child tasks are linked with `parent_task_id`.

## Current Notes

- `application-dev.yml` has garbled Chinese comments, but the config keys are still usable.
- Root `pom.xml` has `java.version = 17`; child modules previously had source/target `21`. Maven currently compiles with `release 17`. Clean this up if the project standardizes on a JDK version.
- The MySQL dependency currently emits a Maven relocation warning. It can be changed later from `mysql:mysql-connector-java` to `com.mysql:mysql-connector-j`.
- There are no business REST controllers yet.
- There are no unit or integration tests yet. `mvn test` mainly verifies compilation and dependency wiring.
