# ADR-0006: Java 21, Spring Boot 4.2.0 and Spring Cloud 2026.0.0

- Status: Accepted
- Date: 2026-12-05

## Context

The project should use current, supported versions to be a credible reference for modern Spring development. Spring Cloud releases are tied to specific Spring Boot versions, and a mismatch fails at startup.

## Decision

- **Java 21** (LTS) for all services.
- **Spring Boot 4.2.0**, the latest stable release at the time of writing.
- **Spring Cloud 2026.0.0**, the release train built on Spring Boot 4.2.
- Boot and Cloud versions are pinned together in the parent POM and always upgraded together.
- Service dependencies are generated from start.spring.io, because Boot 4 changed several starter and artifact names.
- Prefer `RestClient` or `@HttpExchange` clients over the deprecated `RestTemplate` where an HTTP client is needed (for example Payment Service calling the payment provider).
- Use one Jackson version across all services, since Boot 4 defaults to Jackson 3.

## Alternatives considered

- **Spring Boot 4.1.x with Spring Cloud 2025.1.x.** A more settled line, but a version behind.
- **A newer Java LTS.** Java 21 is well supported by the whole stack, and the project does not need newer language features.

## Consequences

**Positive**
- Current framework, current patterns, and a longer support window.
- Virtual threads on Java 21 provide scalable blocking code without reactive complexity.

**Negative**
- A very recent release, so some third-party libraries and tutorials may lag behind. Expect to read current reference docs rather than older guides.
- Older examples that use deprecated APIs need adapting.
- Upgrades must change Boot and Cloud together.
