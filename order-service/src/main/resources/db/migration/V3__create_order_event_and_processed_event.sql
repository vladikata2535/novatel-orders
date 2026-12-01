create table order_event
(
    id             bigserial primary key,
    event_id       uuid        not null unique,
    order_id       uuid        not null references customer_order (id),
    event_type     varchar(40) not null,
    source_service varchar(40) not null,
    occurred_at    timestamptz not null,
    payload        text        not null
);

create index idx_order_event_order on order_event (order_id, occurred_at);

create table processed_event
(
    event_id     uuid primary key,
    processed_at timestamptz not null
);
