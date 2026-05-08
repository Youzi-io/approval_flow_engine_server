create table if not exists process_definition (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    code varchar(64) not null,
    name varchar(100) not null,
    version int not null,
    status tinyint not null default 0,
    form_config json null,
    start_node_id bigint null,
    created_at datetime null,
    published_at datetime null,
    unique key uk_process_definition_tenant_code_version (tenant_id, code, version),
    key idx_process_definition_tenant_code_status (tenant_id, code, status)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_node (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    definition_id bigint not null,
    node_code varchar(64) not null,
    node_name varchar(100) not null,
    node_type varchar(20) not null,
    approver_type varchar(20) null,
    approver_value json null,
    multi_instance varchar(10) null,
    condition_expression text null,
    outgoing_edges json null,
    time_limit int null,
    sort int null,
    unique key uk_process_node_tenant_definition_code (tenant_id, definition_id, node_code),
    key idx_process_node_tenant_definition (tenant_id, definition_id)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_instance (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    definition_id bigint not null,
    definition_code varchar(64) not null,
    business_type varchar(50) null,
    business_id varchar(64) not null,
    initiator varchar(64) not null,
    status varchar(20) not null,
    current_node_ids json null,
    variables json null,
    start_time datetime null,
    end_time datetime null,
    key idx_process_instance_tenant_definition (tenant_id, definition_id),
    key idx_process_instance_tenant_business (tenant_id, business_type, business_id),
    key idx_process_instance_tenant_status (tenant_id, status)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_task (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    instance_id bigint not null,
    node_id bigint not null,
    node_name varchar(100) null,
    task_type varchar(20) not null,
    parent_task_id bigint null,
    assignee varchar(64) null,
    assignee_list json null,
    status varchar(20) not null,
    expire_time datetime null,
    claim_time datetime null,
    complete_time datetime null,
    comment text null,
    version int not null default 0,
    key idx_process_task_tenant_instance (tenant_id, instance_id),
    key idx_process_task_tenant_assignee_status (tenant_id, assignee, status),
    key idx_process_task_tenant_parent (tenant_id, parent_task_id),
    key idx_process_task_tenant_expire (tenant_id, status, expire_time)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_execution (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    instance_id bigint not null,
    task_id bigint null,
    action varchar(64) not null,
    operator varchar(64) null,
    from_node_id bigint null,
    to_node_id bigint null,
    comment text null,
    variables_snapshot json null,
    create_time datetime not null,
    key idx_process_execution_tenant_instance (tenant_id, instance_id),
    key idx_process_execution_tenant_to_node (tenant_id, instance_id, to_node_id),
    key idx_process_execution_tenant_task (tenant_id, task_id)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_audit_log (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    instance_id bigint null,
    task_id bigint null,
    action varchar(64) not null,
    operator varchar(64) null,
    resource_type varchar(64) null,
    resource_id varchar(64) null,
    request_id varchar(128) null,
    client_ip varchar(64) null,
    comment text null,
    detail json null,
    create_time datetime not null,
    key idx_process_audit_tenant_instance (tenant_id, instance_id),
    key idx_process_audit_tenant_operator (tenant_id, operator),
    key idx_process_audit_tenant_action (tenant_id, action)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_notification_outbox (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    event_type varchar(64) not null,
    channel varchar(32) not null default 'all',
    status varchar(20) not null,
    payload json not null,
    retry_count int not null default 0,
    next_retry_time datetime null,
    last_error text null,
    created_at datetime not null,
    updated_at datetime not null,
    sent_at datetime null,
    key idx_process_notification_tenant_status_retry (tenant_id, status, next_retry_time)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_webhook_outbox (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null default 'default',
    event_type varchar(64) not null,
    status varchar(20) not null,
    payload json not null,
    retry_count int not null default 0,
    next_retry_time datetime null,
    last_error text null,
    created_at datetime not null,
    updated_at datetime not null,
    sent_at datetime null,
    key idx_process_webhook_tenant_status_retry (tenant_id, status, next_retry_time)
) engine = InnoDB default charset = utf8mb4;
