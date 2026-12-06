# ADR-0005: Outbox pattern, starting with Order Service

- Status: Accepted
- Date: 2026-12-05

## Context

When Order Service creates an order, it must save the order in its database and publish `OrderCreated` to Kafka. Doing both separately risks a lost event (the order is saved but the publish fails) or a phantom event (the event is published but the database transaction rolls back). A distributed transaction across the database and Kafka is not practical.

## Decision

Use the transactional outbox pattern in Order Service for the `OrderCreated` use case:

1. In one local database transaction, write the order and an outbox row containing the serialized message.
2. A separate publisher reads unsent outbox rows, publishes them to Kafka, and marks them as sent.
3. The publisher starts as a polling publisher in the service. Debezium change data capture is a possible later upgrade.

The pattern is applied to at least this one use case now. Whether to extend it to other publishers (for example Payment Service) is decided in Phase 3 and recorded in a follow-up ADR.

## Alternatives considered

- **Publish directly after commit.** Simple, but a crash between commit and publish loses the event.
- **Publish before commit.** Can emit an event for an order that never exists.
- **Kafka transactions plus the database.** They cannot atomically span both systems.
- **Debezium from the start.** Robust, but adds operational setup that is better introduced after the basic pattern works.

## Consequences

**Positive**
- No lost or phantom events: if the order exists, its event will eventually be published.
- The publish path can be retried safely.

**Negative**
- Delivery is at-least-once, so duplicates are possible and consumers must dedupe by `messageId`.
- An extra table, a publisher process, and cleanup of old rows.
- Publish latency depends on the polling interval until or unless Debezium is adopted.
- The publisher must preserve per-order ordering when it publishes.
