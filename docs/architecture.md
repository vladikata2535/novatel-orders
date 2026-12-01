# Architecture

This document goes one level deeper than the README: which events exist, who produces and consumes
them, and how an order moves through its states.

## Services and data

| Service | Port | Database | Owns topic | Consumer group |
|---|---|---|---|---|
| api-gateway | 8080 | none | none | none |
| order-service | 8081 | `orders` | `orders.events` | `order-service`, plus one `order-service-live-<random>` group per instance |
| billing-service | 8082 | `billing` | `payments.events` | `billing-service` |
| provisioning-service | 8083 | `provisioning` | `provisioning.events` | `provisioning-service` |
| notification-service | 8084 | `notifications` | none | `notification-service` |
| web | 3000 | none | none | none |

Every service reads and writes only its own database. The only way one service learns something
from another is an event on a topic.

## Topics

| Topic | Partitions | Key | Producer |
|---|---|---|---|
| `orders.events` | 3 | order id | order-service (through the outbox) |
| `payments.events` | 3 | order id | billing-service |
| `provisioning.events` | 3 | order id | provisioning-service |
| `<topic>.<consumer group>.DLT` | 3 | original key | the consumer that gave up on a record |

The topic owner creates its topic at startup with a `NewTopic` bean, and every consumer creates its
own dead letter topics. Auto creation is switched off in Docker Compose and Kubernetes, so a typo
in a topic name fails loudly instead of creating an empty topic.

Records are JSON. The `type` property selects the event class; the classes live in `common-events`
as records under a sealed interface per topic (`OrderEvent`, `PaymentEvent`, `ProvisioningEvent`),
so a listener can `switch` over the events of its topic and the compiler checks that every case is
handled. Every record carries the `X-Correlation-Id` header of the HTTP request that started the
order.

## Event catalogue

Every event has `eventId` (UUID), `orderId` (UUID) and `occurredAt` (instant) in addition to the
fields below.

| Event | Producer | Topic | Consumers | Fields |
|---|---|---|---|---|
| `OrderCreated` | order-service | `orders.events` | billing | `customerId`, `planCode`, `monthlyPrice`, `phoneNumber` |
| `RefundRequested` | order-service | `orders.events` | billing | `reason` |
| `OrderStatusChanged` | order-service | `orders.events` | order-service live listeners | `previousStatus`, `status` |
| `PaymentCompleted` | billing-service | `payments.events` | order, provisioning | `paymentId`, `customerId`, `planCode`, `phoneNumber`, `amount` |
| `PaymentFailed` | billing-service | `payments.events` | order, notification | `customerId`, `reason` |
| `PaymentRefunded` | billing-service | `payments.events` | order, notification | `paymentId`, `customerId`, `amount` |
| `ServiceActivated` | provisioning-service | `provisioning.events` | order, notification | `phoneNumber`, `planCode`, `iccid` |
| `ActivationFailed` | provisioning-service | `provisioning.events` | order | `phoneNumber`, `reason` |

The live listeners of order-service read all three topics to feed the browser, so in the UI every
event shows up in the live feed.

Events that answer another event get a deterministic id derived from the id of the event they answer
(`EventIds.derivedFrom`). If billing charges an order, crashes before committing its offset and
handles the same `OrderCreated` again, it skips it thanks to the processed event table; if it had
already published `PaymentCompleted` but failed before its database commit, the second attempt
publishes a `PaymentCompleted` with the same id, and downstream consumers drop it as a duplicate.

## Order status machine

```mermaid
stateDiagram-v2
    [*] --> PENDING: POST /api/v1/orders
    PENDING --> PAID: PaymentCompleted
    PENDING --> REJECTED: PaymentFailed
    PAID --> ACTIVE: ServiceActivated
    PAID --> FAILED: ActivationFailed / publish RefundRequested
    FAILED --> REFUNDED: PaymentRefunded
    ACTIVE --> [*]
    REJECTED --> [*]
    REFUNDED --> [*]
```

The allowed transitions live in `OrderStatus`. When an event arrives that does not fit the current
status, for example a late `ActivationFailed` for an order that is already `ACTIVE`, order-service
records it in the timeline, logs it and leaves the status alone. Every successful transition writes
an `OrderStatusChanged` event to the outbox.

## Consumer pipeline

Each consumer follows the same steps:

1. The record interceptor puts the correlation id from the record header into the logging MDC.
2. The message converter turns the JSON into the event class. Records that cannot be parsed fail here
   and go straight to the dead letter topic.
3. In one database transaction the service inserts the event id into `processed_event`
   (`insert ... on conflict do nothing`). If no row was inserted the event is a duplicate and is
   skipped. Otherwise it does its work and, for billing and provisioning, publishes the result and
   waits for the broker to acknowledge it.
4. After the transaction commits, the listener acknowledges the record and the offset is committed.
5. If anything throws, `DefaultErrorHandler` retries three times with exponential back off (0.5 s,
   1 s, 2 s) and then publishes the record to `<topic>.<group>.DLT` with the exception in the
   headers. Exceptions that cannot succeed on a retry (`InvalidEventException`, conversion errors)
   skip the retries.

## Outbox

`OrderService.place` saves the order, its first status history row, the `OrderCreated` timeline
entry and an `outbox_event` row in one transaction. A scheduled `OutboxPublisher` selects unpublished
rows with `for update skip locked`, sends them in id order and marks each one published after the
broker acknowledges it. It stops at the first failure, so later events of the same order are never
published ahead of an earlier one. Several order-service replicas can run the publisher at the same
time because `skip locked` gives each of them different rows.

## Live updates

The browser opens a Server-Sent Events stream on order-service through nginx and the gateway. Every
order-service instance runs a listener in its own consumer group, so every instance sees every event
no matter which instance processed it. The listener publishes a Spring application event, and
`LiveEventHub` forwards it to the open streams: the event feed gets every event, and an order page
gets a fresh snapshot of its order whenever an `OrderStatusChanged` for that order arrives. Because
`OrderStatusChanged` leaves through the outbox after the transaction commits, the snapshot always
shows committed data.
