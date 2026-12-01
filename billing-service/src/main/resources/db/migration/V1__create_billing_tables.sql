create table payment
(
    id             uuid primary key,
    order_id       uuid          not null unique,
    customer_id    varchar(20)   not null,
    plan_code      varchar(20)   not null,
    phone_number   varchar(20)   not null,
    amount         numeric(8, 2) not null,
    status         varchar(20)   not null,
    failure_reason varchar(60),
    created_at     timestamptz   not null,
    updated_at     timestamptz   not null
);

create table processed_event
(
    event_id     uuid primary key,
    processed_at timestamptz not null
);
