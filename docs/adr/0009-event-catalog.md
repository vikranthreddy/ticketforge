# ADR-0009: Event Catalog with Flyway, an explicit event lifecycle and ownership checks in the service

- Status: Accepted
- Date: 2026-12-12

## Context

The Event Catalog is the first service with its own database and the first resource server behind the gateway, so its choices become the pattern for the others. It holds venues and events, which organizers manage and everyone can browse.

## Decision

- **Flyway owns the schema.** Migrations are plain SQL, and Hibernate only validates (`ddl-auto: validate`). Sample data lives in `db/dev` and loads only with the `dev` profile.
- **Scope.** Venue and Event now. Section and PriceTier follow in a new migration, when Inventory needs a seat map.
- **Lifecycle.** `DRAFT` to `PUBLISHED` to `CANCELLED`, enforced by methods on the entity. Only drafts can be edited or deleted.
- **Roles in the security config, ownership in the service.** Admins manage venues. Organizers manage their own events, matched by the token's `sub`, and admins manage any event. Drafts and other organizers' events answer 404, so their existence is not revealed.
- **Optimistic locking.** An update must send the `version` it read. An outdated version answers 409.
- **Errors are RFC 9457 `problem+json`**, with an `errors` map for invalid fields.
- **Tests run against a real Postgres** through Testcontainers.

## Alternatives considered

- **Liquibase.** Its main strengths are support for several databases and scripted rollbacks. Every service here uses PostgreSQL, and mistakes are fixed with a new migration.
- **Hibernate `ddl-auto: update`.** Keeps no history and cannot rename columns or move data.
- **H2 for tests.** Faster to start, but it behaves differently from PostgreSQL in types, constraints and locking.

## Consequences

**Positive**
- Later services can copy the same structure for security, errors, correlation IDs and tests.
- `publish` and `cancel` are single transactions, which is where the outbox message will be written.

**Negative**
- A published event cannot be corrected, only cancelled. Editing it needs a change event for consumers, so this waits for Kafka.
- The security config and correlation ID filter will be repeated in each service until they move to `libs/common-security`.
- Running the tests requires Docker.
