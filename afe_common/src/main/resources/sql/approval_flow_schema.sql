create table if not exists process_definition (
    id bigint primary key auto_increment,
    code varchar(64) not null,
    name varchar(100) not null,
    version int not null,
    status tinyint not null default 0,
    form_config json null,
    start_node_id bigint null,
    created_at datetime null,
    published_at datetime null,
    unique key uk_process_definition_code_version (code, version),
    key idx_process_definition_code_status (code, status)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_node (
    id bigint primary key auto_increment,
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
    unique key uk_process_node_definition_code (definition_id, node_code),
    key idx_process_node_definition (definition_id)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_instance (
    id bigint primary key auto_increment,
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
    key idx_process_instance_definition (definition_id),
    key idx_process_instance_business (business_type, business_id),
    key idx_process_instance_status (status)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_task (
    id bigint primary key auto_increment,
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
    key idx_process_task_instance (instance_id),
    key idx_process_task_assignee_status (assignee, status),
    key idx_process_task_parent (parent_task_id)
) engine = InnoDB default charset = utf8mb4;

create table if not exists process_execution (
    id bigint primary key auto_increment,
    instance_id bigint not null,
    task_id bigint null,
    action varchar(20) not null,
    operator varchar(64) null,
    from_node_id bigint null,
    to_node_id bigint null,
    comment text null,
    variables_snapshot json null,
    create_time datetime not null,
    key idx_process_execution_instance (instance_id),
    key idx_process_execution_to_node (instance_id, to_node_id),
    key idx_process_execution_task (task_id)
) engine = InnoDB default charset = utf8mb4;
