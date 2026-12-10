# TicketForge Architecture

Version 1.1: written in Phase 0, updated in Phase 1 with the Auth Server and API Gateway. This is a living document.

## 1. Goals

- Handle flash-sale traffic without ever selling a seat twice.
- Keep the system responsive and fair under bursts of hundreds of thousands of buyers.
- Demonstrate async microservices, OAuth2, Kafka, RabbitMQ, Kubernetes and AWS in one coherent system.

## 2. Architecture principles

1. **Async-first.** Services communicate through messages (Kafka and RabbitMQ), never through direct calls. See [ADR-0004](adr/0004-async-first-communication.md).
2. **Sync only at the edge.** The allowed synchronous hops are:
   - browser to API Gateway to one service
   - local JWT validation in each service (signature check, no call to the Auth Server)
   - token issuance by the Auth Server
   - the payment provider call, isolated inside Payment Service
3. **Commands return `202 Accepted`** with an ID. The UI follows progress through SSE or WebSocket.
4. **Each service owns its data.** No cross-service database access.
5. **Local read models instead of cross-service lookups.** Order and Inventory keep copies of the catalog data they need, built from events.
6. **Reliable publishing with the outbox pattern**, starting with Order Service publishing `OrderCreated`. See [ADR-0005](adr/0005-outbox-pattern.md).
7. **Idempotent consumers everywhere.** Delivery is at-least-once, so every consumer dedupes by `messageId`.

## 3. System context

```mermaid
flowchart LR
  C["Customer App (Angular)"] --> GW["API Gateway"]
  A["Admin App (Angular)"] --> GW
  GW --> AUTH["Auth Server"]
  GW --> CAT["Event Catalog"]
  GW --> Q["Queue Service"]
  GW --> ORD["Order Service"]
  CAT -. Kafka .-> ORD
  CAT -. Kafka .-> INV["Inventory"]
  ORD -. Kafka .-> INV
  ORD -. Kafka .-> PAY["Payment"]
  ORD -. Kafka .-> TKT["Ticket"]
  ORD -. RabbitMQ .-> NOTIF["Notification"]
  PAY --> PSP[("Payment provider")]
```

Solid arrows are synchronous calls at the edge. Dotted arrows are asynchronous messages.

## 4. Services and responsibilities

| Service | Owns | Publishes | Consumes |
|---|---|---|---|
| API Gateway | Routing, JWT validation, CORS, correlation IDs, rate limits (Phase 4) | none | none |
| Auth Server | Users, clients, tokens | none | none |
| Event Catalog | Event, Venue, Section, PriceTier | `EventPublished`, `PriceChanged` | none |
| Queue Service | Waiting room positions (Redis) | admission signals to the UI over SSE/WebSocket | none |
| Inventory | Seat, SeatHold | `SeatReserved`, `SeatReservationFailed`, `SeatHoldExpired`, `SeatReleased` | `EventPublished`, `ReserveSeat`, `ReleaseSeat` |
| Order | Order, OrderItem, SagaState, OutboxMessage, read model of events and prices | `OrderCreated`, `ReserveSeat`, `ProcessPayment`, `ReleaseSeat`, `RefundPayment`, `OrderConfirmed`, `OrderCancelled` | `EventPublished`, `PriceChanged`, `SeatReserved`, `SeatReservationFailed`, `SeatHoldExpired`, `SeatReleased`, `PaymentCompleted`, `PaymentFailed` |
| Payment | Payment, Refund | `PaymentCompleted`, `PaymentFailed` | `ProcessPayment`, `RefundPayment` |
| Ticket | Ticket | `TicketIssued` | `OrderConfirmed` |
| Notification | NotificationLog | none | `OrderConfirmed`, `OrderCancelled`, `TicketIssued` (via RabbitMQ) |

## 5. Key flows

### 5.1 Purchase, happy path

```mermaid
sequenceDiagram
  participant UI as Angular
  participant ORD as Order Service
  participant K as Kafka
  participant INV as Inventory
  participant PAY as Payment
  participant TKT as Ticket
  participant N as Notification

  UI->>ORD: POST /orders
  ORD->>ORD: save order PENDING and outbox row (one transaction)
  ORD-->>UI: 202 Accepted with orderId
  ORD->>K: OrderCreated (outbox publisher)
  ORD->>K: ReserveSeat
  K->>INV: ReserveSeat
  INV->>K: SeatReserved
  K->>ORD: SeatReserved
  ORD->>K: ProcessPayment
  K->>PAY: ProcessPayment
  PAY->>K: PaymentCompleted
  K->>ORD: PaymentCompleted
  ORD->>K: OrderConfirmed
  ORD-->>UI: status CONFIRMED over SSE
  K->>TKT: OrderConfirmed
  TKT->>K: TicketIssued
  K->>N: OrderConfirmed / TicketIssued (via RabbitMQ)
  N-->>UI: confirmation email
```

### 5.2 Purchase, payment fails (compensation)

```mermaid
sequenceDiagram
  participant UI as Angular
  participant ORD as Order Service
  participant K as Kafka
  participant INV as Inventory
  participant PAY as Payment

  K->>ORD: SeatReserved
  ORD->>K: ProcessPayment
  K->>PAY: ProcessPayment
  PAY->>K: PaymentFailed
  K->>ORD: PaymentFailed
  ORD->>K: ReleaseSeat
  K->>INV: ReleaseSeat
  INV->>K: SeatReleased
  K->>ORD: SeatReleased
  ORD->>K: OrderCancelled
  ORD-->>UI: status FAILED over SSE
```

### 5.3 Seat hold expires

```mermaid
sequenceDiagram
  participant UI as Angular
  participant ORD as Order Service
  participant K as Kafka
  participant INV as Inventory

  INV->>INV: hold TTL expires in Redis
  INV->>K: SeatHoldExpired
  K->>ORD: SeatHoldExpired
  ORD->>K: OrderCancelled
  ORD-->>UI: status EXPIRED over SSE
```

### 5.4 A request at the edge

Every client request takes this path through the gateway ([ADR-0008](adr/0008-api-gateway.md)):

```mermaid
sequenceDiagram
  participant UI as Angular
  participant GW as API Gateway
  participant AUTH as Auth Server
  participant SVC as Service

  Note over GW,AUTH: once, then cached: GET /.well-known/openid-configuration and /oauth2/jwks
  UI->>GW: request with Authorization: Bearer token
  GW->>GW: correlation ID: reuse a valid X-Correlation-Id or generate one
  GW->>GW: CORS check (preflights answered here, before authentication)
  GW->>GW: validate JWT locally (signature, exp, iss) and apply coarse rules
  GW->>SVC: forward with Authorization and X-Correlation-Id
  SVC->>SVC: validate JWT again, fine-grained authorization
  SVC-->>GW: response
  GW-->>UI: response with X-Correlation-Id, one access-log line
```

The browser gets tokens from the Auth Server directly (Authorization Code with PKCE), not through the gateway.

## 6. Messaging topology (initial)

**Kafka** carries domain events and saga commands. Topics are partitioned by the keys below.

| Topic | Contents | Key |
|---|---|---|
| `catalog.events` | `EventPublished`, `PriceChanged` | `eventId` |
| `order.events` | `OrderCreated`, `OrderConfirmed`, `OrderCancelled` | `orderId` |
| `inventory.commands` | `ReserveSeat`, `ReleaseSeat` | `eventId` (single-writer partition per event) |
| `inventory.events` | `SeatReserved`, `SeatReservationFailed`, `SeatHoldExpired`, `SeatReleased` | `orderId` |
| `payment.commands` | `ProcessPayment`, `RefundPayment` | `orderId` |
| `payment.events` | `PaymentCompleted`, `PaymentFailed` | `orderId` |
| `ticket.events` | `TicketIssued` | `orderId` |

**RabbitMQ** carries task queues for work that needs retries, delays and dead-lettering: an email queue and a ticket PDF generation queue, each with a delayed retry queue and a dead-letter queue.

### Message envelope

Every message uses the same envelope:

```json
{
  "messageId": "uuid, used for idempotency",
  "type": "OrderCreated",
  "occurredAt": "2026-12-05T10:15:30Z",
  "correlationId": "uuid, carried across the whole flow",
  "version": 1,
  "payload": {}
}
```

## 7. Data ownership

| Store | Used by | Notes |
|---|---|---|
| PostgreSQL (one database per service) | Catalog, Inventory, Order, Payment, Ticket, Notification | Flyway migrations, no shared schemas |
| Redis | Inventory (seat holds), Queue Service (waiting room), Gateway (rate limits), caches | Holds use `SET NX EX`, with a DB constraint as the final guard against double booking |
| S3 | Ticket Service | Generated ticket PDFs and QR codes |

## 8. Non-functional requirements (targets to validate)

- Zero oversold seats, proven by load tests.
- Read endpoints p95 under 500 ms during a simulated flash sale of 5,000 to 10,000 virtual users.
- Services survive broker and service restarts without losing or double-processing messages.
- Poison messages land in a dead-letter queue and can be inspected and replayed.
- A single purchase can be traced across every service in one distributed trace.

## 9. Open questions

- Polling outbox publisher vs Debezium: start with polling, revisit in Phase 3.
- Whether the Queue Service uses WebFlux or MVC with virtual threads.
- ~~Auth Server: Spring Authorization Server vs Keycloak.~~ Decided: Spring Authorization Server ([ADR-0007](adr/0007-auth-server.md)).
- Kafka on AWS: MSK vs self-managed (Strimzi) on EKS.

## 10. Decision log

See the [ADR index](adr/) and the table in the root [README](../README.md).
