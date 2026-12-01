# NovaTel Orders

[![CI](https://github.com/vladikata2535/novatel-orders/actions/workflows/ci.yml/badge.svg)](https://github.com/vladikata2535/novatel-orders/actions/workflows/ci.yml)
[![End-to-end](https://github.com/vladikata2535/novatel-orders/actions/workflows/e2e.yml/badge.svg)](https://github.com/vladikata2535/novatel-orders/actions/workflows/e2e.yml)
![Java 21](https://img.shields.io/badge/Java-21-blue)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-green)

A customer of NovaTel, a fictional mobile operator, orders a new subscription plan. The order is
accepted immediately and then travels through four independent services: billing charges the
customer, provisioning activates the SIM card, notification tells the customer what happened, and
the order service keeps track of where the order is. The services never call each other. They react
to events on Kafka, each with its own database, so any of them can be slow, restarted or scaled out
without the others noticing, and a failure late in the flow is undone by a compensating event rather
than a distributed transaction. All customers, plans and numbers are invented.

| New order | Order timeline while the saga runs | Live event feed |
|---|---|---|
| ![New order](docs/screenshots/new-order.png) | ![Order timeline](docs/screenshots/order-timeline.png) | ![Live event feed](docs/screenshots/live-feed.png) |

## Architecture

```mermaid
flowchart LR
    browser[Browser] --> web[web<br/>nginx :3000]
    web -->|/api| gateway[api-gateway :8080]
    gateway --> order[order-service :8081]
    gateway --> notification[notification-service :8084]

    order -->|outbox| orders[(orders.events)]
    orders --> billing[billing-service :8082]
    billing --> payments[(payments.events)]
    payments --> order
    payments --> provisioning[provisioning-service :8083]
    payments --> notification
    provisioning --> prov[(provisioning.events)]
    prov --> order
    prov --> notification

    order --- orderdb[(orders db)]
    billing --- billingdb[(billing db)]
    provisioning --- provdb[(provisioning db)]
    notification --- notificationdb[(notifications db)]
```

Kafka runs in KRaft mode, every topic has three partitions and every record is keyed by order id.
PostgreSQL hosts one database and one user per service. The event catalogue and the order status
machine are described in [docs/architecture.md](docs/architecture.md).

### Happy path

```mermaid
sequenceDiagram
    participant C as Client
    participant O as order-service
    participant B as billing-service
    participant P as provisioning-service
    participant N as notification-service
    C->>O: POST /api/v1/orders
    O-->>C: 202 Accepted (PENDING)
    O->>B: OrderCreated
    B->>O: PaymentCompleted
    O->>O: PENDING to PAID
    B->>P: PaymentCompleted
    P->>O: ServiceActivated
    O->>O: PAID to ACTIVE
    P->>N: ServiceActivated
    N->>N: SMS to the customer
```

### Compensation

```mermaid
sequenceDiagram
    participant O as order-service
    participant B as billing-service
    participant P as provisioning-service
    participant N as notification-service
    O->>B: OrderCreated
    B->>P: PaymentCompleted
    B->>O: PaymentCompleted
    O->>O: PENDING to PAID
    P->>O: ActivationFailed
    O->>O: PAID to FAILED
    O->>B: RefundRequested
    B->>O: PaymentRefunded
    O->>O: FAILED to REFUNDED
    B->>N: PaymentRefunded
    N->>N: email to the customer
```

## Quick start

Requirements: Docker with Compose.

```bash
docker compose up --build
```

The first build downloads Maven and npm dependencies and takes a few minutes. When every container is
healthy:

| What | Where |
|---|---|
| Web app | http://localhost:3000 |
| API gateway | http://localhost:8080 |
| Swagger UI of order-service | http://localhost:8081/swagger-ui.html |
| Kafka UI | http://localhost:8090 |
| Prometheus metrics | http://localhost:8081/actuator/prometheus (same path on every service) |

Open the web app, go to **Live events** and run the demo in another terminal:

```bash
scripts/demo.sh
```

It places ten orders through the gateway and prints their final status. Customer numbers ending in 9
fail the credit check on plans above 40 EUR, phone numbers starting with 0899 are reserved and fail
activation, and every other activation fails with a 10% chance, so the output always contains
`ACTIVE`, `REJECTED` and `REFUNDED` orders. In Kafka UI the topics, their partitions, the messages
with their headers and the lag of each consumer group are visible.

Requests by hand:

```bash
curl -i -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: my-first-order" \
  -d '{"customerId":"NT-100201","planCode":"NOVA-M","phoneNumber":"0888123456"}'

curl http://localhost:8080/api/v1/orders/<orderId>
curl "http://localhost:8080/api/v1/orders?status=ACTIVE&page=0&size=20"
curl "http://localhost:8080/api/v1/notifications?orderId=<orderId>"
curl -N http://localhost:8080/api/v1/events/stream
```

`grep my-first-order` over `docker compose logs` shows the same order passing through every service.
`docker compose down -v` stops everything and removes the database volume.

### Running a service from the IDE

Every service reads `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and `KAFKA_BOOTSTRAP_SERVERS`, with defaults
for a database on `localhost:5432` and Kafka on `localhost:9092`. Start the infrastructure with
`docker compose up kafka postgres`, set `KAFKA_BOOTSTRAP_SERVERS=localhost:9094` (the port Kafka is
published on) and the database variables of the service, and run its `*Application` class from the
IDE. The web app runs with `npm run dev` in `web/` and proxies `/api` to the gateway on port 8080.

## Running on Kubernetes

Requirements: Docker, [kind](https://kind.sigs.k8s.io/) and kubectl.

```bash
scripts/k8s-up.sh
BASE_URL=http://localhost:30080 scripts/demo.sh
scripts/k8s-down.sh
```

`k8s-up.sh` creates a kind cluster with ports 30000 and 30080 mapped to the host, builds the images,
loads them into the cluster, applies `k8s/overlays/local` and waits for every rollout. The web app is
then on http://localhost:30000 and the gateway on http://localhost:30080.

The manifests live in `k8s/base`: a `novatel` namespace, Kafka and PostgreSQL as single replica
StatefulSets with persistent volumes, and for every service a Deployment with readiness and liveness
probes and resource limits, a ClusterIP Service, a ConfigMap and a Secret with its database
credentials. order-service and billing-service run two replicas. The `local` overlay pins the image
tags to the locally built `:local` images.

### Watching a consumer group rebalance

Every topic has three partitions, so up to three billing pods can share the work:

```bash
kubectl -n novatel exec kafka-0 -- /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe --group billing-service

kubectl -n novatel scale deployment/billing-service --replicas=3
kubectl -n novatel rollout status deployment/billing-service

kubectl -n novatel exec kafka-0 -- /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe --group billing-service
```

With two replicas one pod owns two partitions of `orders.events` and the other owns one. After
scaling to three, each pod owns exactly one; a fourth replica would stay idle.
`kubectl -n novatel logs deployment/billing-service | grep -i "partitions assigned"` shows the
rebalance from the consumers' side.

## Design decisions

**Database per service.** Each service owns its schema and its Flyway migrations, and nothing else
reads it. Billing keeps its own copy of the customer and plan on the payment instead of asking order
service. This duplicates a little data, but no service can break another by changing a table.

**Choreography instead of orchestration.** No central coordinator tells the services what to do;
each reacts to the events it cares about. With four steps and one compensation the flow stays easy
to follow, and the state machine in order-service is the one place that knows the whole picture. A
longer flow with more branches would be a reason to move to an orchestrating saga service.

**Transactional outbox.** Saving an order and publishing to Kafka cannot be one transaction. The
order service writes the event to an `outbox_event` table in the same transaction as the order, and
a scheduled publisher sends it afterwards. If Kafka is down the order is still accepted and the
event goes out once the broker is back; without the outbox the order would exist with nobody ever
charging it. Billing and provisioning publish their result before committing their own transaction
instead, and rely on deterministic event ids so that a retry produces the same event, not a second
one.

**Idempotent consumers.** Kafka delivers at least once, so every consumer records processed event ids
in a `processed_event` table inside the same transaction as its work and skips anything it has seen
before. Offsets are committed manually after that transaction succeeds.

**Keys and partitions.** Every record is keyed by order id, so all events of one order land in the
same partition and are handled in order by one consumer at a time, while different orders are
processed in parallel across partitions and pods.

**Retries and dead letter topics.** A failing record is retried three times with exponential back
off and then moved to a dead letter topic per topic and consumer group, so one bad message does not
block the partition. Messages that can never succeed, such as malformed JSON, go there without
retries.

**Correlation ids.** The gateway adds an `X-Correlation-Id` header to every request that has none. The
order service stores it with the outbox row, every producer copies it to the record headers, and
every consumer puts it into the logging MDC, so one id follows an order through all five services.

**Live updates over Server-Sent Events.** The browser only needs updates from the server, so SSE is
enough and passes through nginx and the gateway as an ordinary HTTP response. Each order-service
instance consumes all events with its own consumer group and pushes them to the streams it holds;
the UI falls back to polling every three seconds if the stream keeps failing.

## Testing

```bash
./mvnw verify
cd web && npm run lint && npm run typecheck && npm test && npm run build
```

- **Unit tests** cover the order state machine, the saga handler, the outbox publisher, the billing
  rules and refunds, the activation simulator and ICCID check digits, notification texts, the shared
  event JSON and the gateway's routing and correlation ids.
- **Integration tests** (`*IT`, Testcontainers with Kafka and PostgreSQL, Awaitility for the
  asynchronous parts) send real events to each service and assert the published events and the
  database state, including duplicates that are processed once, poison messages that end up in the
  dead letter topic and the SSE streams. They need Docker and are skipped without it.
- **Web tests** (Vitest and React Testing Library) cover form validation, the timeline for every final
  status and the stream hook's reconnect and polling fallback with a fake `EventSource`.
- **CI** runs all of the above and builds every image. A second workflow starts the stack with Docker
  Compose and on a kind cluster and runs the demo script against both.

## Possible improvements

- Avro or Protobuf with a schema registry instead of JSON with a type property.
- Distributed tracing with OpenTelemetry instead of a correlation id header.
- A Helm chart, and the Strimzi operator for Kafka instead of a hand written StatefulSet.
- An orchestrating saga service if the flow grows more steps and branches.
- A shared starter for the consumer plumbing that every service currently repeats.
