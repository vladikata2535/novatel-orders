create table notification
(
    id        uuid primary key,
    event_id  uuid         not null unique,
    order_id  uuid         not null,
    channel   varchar(10)  not null,
    recipient varchar(40)  not null,
    message   varchar(300) not null,
    sent_at   timestamptz  not null
);

create index idx_notification_order on notification (order_id, sent_at);

create table processed_event
(
    event_id     uuid primary key,
    processed_at timestamptz not null
);
