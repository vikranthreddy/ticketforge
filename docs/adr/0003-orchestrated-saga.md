# ADR-0003: Orchestrated saga in Order Service

- Status: Accepted
- Date: 2026-12-05

## Context

A purchase spans several services: reserve a seat (Inventory), take payment (Payment), then confirm the order and issue tickets. There is no distributed transaction, so failures must be handled with compensating actions, such as releasing a seat or refunding a payment.

## Decision

Order Service acts as the saga orchestrator. It owns an explicit state machine (`PENDING → RESERVED → PAID → CONFIRMED`, or `FAILED` and `CANCELLED` with compensations). It sends commands (`ReserveSeat`, `ProcessPayment`, `ReleaseSeat`, `RefundPayment`) over Kafka and reacts to the resulting events. Timeouts are modeled as events, for example `SeatHoldExpired`, so no step can hang forever.

## Alternatives considered

- **Choreography.** Each service reacts to the others' events with no central coordinator. It avoids a coordinator, but the overall flow is spread across services and is harder to follow, debug and change.

## Consequences

**Positive**
- One place shows the state of every purchase, which makes debugging, tracing and testing easier.
- Compensation logic is explicit and testable.
- The UI can show saga state directly.

**Negative**
- Order Service becomes a coordination hotspot and must stay lean and highly available.
- The orchestrator knows the steps of the flow, so a new step means a change in Order Service.
- Saga state must be persisted and every step must be idempotent.
