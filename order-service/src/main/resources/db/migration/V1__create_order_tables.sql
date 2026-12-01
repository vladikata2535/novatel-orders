create table plan
(
    code          varchar(20) primary key,
    name          varchar(60)   not null,
    monthly_price numeric(8, 2) not null,
    data_gb       integer       not null,
    description   varchar(200)  not null
);

create table customer_order
(
    id            uuid primary key,
    customer_id   varchar(20)   not null,
    plan_code     varchar(20)   not null references plan (code),
    phone_number  varchar(20)   not null,
    monthly_price numeric(8, 2) not null,
    status        varchar(20)   not null,
    created_at    timestamptz   not null,
    updated_at    timestamptz   not null,
    version       bigint        not null
);

create index idx_customer_order_status_created on customer_order (status, created_at desc);
create index idx_customer_order_created on customer_order (created_at desc);

create table order_status_history
(
    id         bigserial primary key,
    order_id   uuid        not null references customer_order (id),
    status     varchar(20) not null,
    changed_at timestamptz not null
);

create index idx_order_status_history_order on order_status_history (order_id);

create table outbox_event
(
    id             bigserial primary key,
    event_id       uuid        not null unique,
    aggregate_id   uuid        not null,
    topic          varchar(80) not null,
    event_type     varchar(40) not null,
    payload        text        not null,
    correlation_id varchar(64),
    created_at     timestamptz not null,
    published_at   timestamptz
);

create index idx_outbox_event_unpublished on outbox_event (id) where published_at is null;
