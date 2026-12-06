# ADR-0002: Kafka for events and commands, RabbitMQ for task queues

- Status: Accepted
- Date: 2026-12-05

## Context

The system needs asynchronous messaging for two different kinds of work:

1. Business events and saga commands that many services may consume, that must be ordered per entity, and that are valuable to replay.
2. Background tasks, such as sending an email or generating a ticket PDF, that need retries with delays, routing, and dead-lettering.

## Decision

- **Kafka** carries domain events and saga commands (for example `OrderCreated`, `ReserveSeat`, `PaymentCompleted`). Topics are partitioned by the business key (`orderId` or `eventId`) to preserve per-entity ordering.
- **RabbitMQ** carries task queues for work that needs delayed retries and dead-letter handling. Notification Service and ticket PDF generation consume from RabbitMQ.

## Alternatives considered

- **Kafka only.** Retries with delays and dead-lettering are possible but need custom topic topology and code.
- **RabbitMQ only.** Simple routing and retries, but no replayable log and weaker support for many independent consumers reading the same history.

## Consequences

**Positive**
- Each broker is used for what it is best at, with a clear rule for choosing: shared business facts go to Kafka, individual jobs go to RabbitMQ.
- New consumers, such as analytics and dynamic pricing, can read Kafka history without changing producers.
- Delayed retries and DLQs for notifications are built in.

**Negative**
- Two brokers to run, monitor and secure locally and on AWS.
- Developers must understand both delivery models. Both are at-least-once, so consumers must be idempotent.
- Tracing needs context propagation through both brokers' message headers.
