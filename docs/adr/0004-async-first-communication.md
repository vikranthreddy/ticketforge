# ADR-0004: Async-first inter-service communication

- Status: Accepted
- Date: 2026-12-05

## Context

TicketForge must absorb sudden traffic spikes and keep working when individual services are slow or down. Chains of synchronous calls between services couple availability and latency, and make load spikes cascade.

## Decision

Services communicate asynchronously through Kafka (domain events and saga commands) and RabbitMQ (task queues). Direct service-to-service calls are not allowed.

The permitted synchronous hops are:

- browser to API Gateway to a single service
- local JWT validation in each service (signature check, no call to the Auth Server)
- token issuance by the Auth Server
- the payment provider call, isolated inside Payment Service behind timeouts, retries and a circuit breaker

Supporting rules:

- Write operations return `202 Accepted` with an ID. Clients follow progress over SSE or WebSocket, with polling as a fallback.
- Services keep local read models built from events instead of querying other services.
- Every consumer is idempotent and dedupes by `messageId`.
- Timeouts and expiries are modeled as events.
- Adding a direct service-to-service call requires a new ADR.

Spring MVC with virtual threads is the default programming model. WebFlux is used only where long-lived idle connections dominate (API Gateway, Queue Service).

## Alternatives considered

- **REST between services with Resilience4j.** Simpler to build and debug, but it couples availability and latency across services and does not smooth load spikes.
- **Mixed model with sync reads between services.** Convenient, but it reintroduces runtime coupling and is easy to let grow.

## Consequences

**Positive**
- Temporal decoupling: a service outage does not break its callers.
- Natural load leveling during flash sales.
- New consumers can be added without changing producers.
- A replayable event history.

**Negative**
- Eventual consistency everywhere, and the UI needs in-progress and failed states.
- More failure modes to design for and test: duplicates, reordering, poison messages.
- Debugging needs distributed tracing across both brokers.
- Local read models need careful event versioning and backfill.
