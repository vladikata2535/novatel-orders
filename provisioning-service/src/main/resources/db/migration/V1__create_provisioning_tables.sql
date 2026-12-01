create table activation
(
    id             uuid primary key,
    order_id       uuid        not null unique,
    phone_number   varchar(20) not null,
    plan_code      varchar(20) not null,
    status         varchar(20) not null,
    iccid          varchar(22),
    failure_reason varchar(60),
    created_at     timestamptz not null
);

create table processed_event
(
    event_id     uuid primary key,
    processed_at timestamptz not null
);
