# ADR-0007: Spring Authorization Server for identity, no service discovery for now

- Status: Accepted
- Date: 2026-12-06

## Context

TicketForge needs an OAuth2/OIDC identity provider with three roles (customer, organizer, admin). The Angular app is a public client that cannot keep a secret, so it must use the Authorization Code flow with PKCE. Every service validates JWTs locally.

Phase 1 also needs a way for the API Gateway to find the services it routes to. Spring Cloud offers Eureka for discovery, but the project moves to Kubernetes in Phase 6, where DNS-based service names already solve this.

## Decision

**Identity provider.** Build the Auth Server (`services/auth-server`, port 9000) with Spring Authorization Server, which is part of Spring Security 7 and ships through Spring Boot's OAuth2 authorization server starter.

- The Angular app is registered as a public client (no secret) with `requireProofKey(true)`, so PKCE is mandatory.
- Access tokens are short-lived (15 minutes). Spring Authorization Server issues no refresh tokens to public clients, so the app renews through the login session (corrected on 2026-12-12, see [ADR-0010](0010-angular-customer-app.md)). A token customizer adds a `roles` claim for resource servers to authorize on.
- Users and clients start in memory for development. They move to JDBC storage in `auth_db` once the flow works, and the signing key moves to a keystore or AWS Secrets Manager before more than one instance runs.
- The issuer URL is `http://localhost:9000` and must match exactly in the Gateway and every resource server.

**Service discovery.** Do not use Eureka. The Gateway routes to static hostnames, which are Docker Compose service names locally and Kubernetes Service names from Phase 6. Spring Cloud Config is also skipped for now: configuration comes from `application.yml` plus environment variables, and can be revisited later.

## Alternatives considered

- **Keycloak.** A full-featured identity server with an admin UI, user management and social login out of the box, and much less code to write. It remains the fallback if Spring Authorization Server becomes a time sink. It was not chosen because building the server in Spring shows more of the framework, gives full control over token claims and flows, and keeps the whole stack in one language.
- **A hosted provider (Cognito, Auth0).** Least effort, but it hides the OAuth2 mechanics the project is meant to practice and adds an external dependency.
- **Eureka for discovery.** Familiar and well documented, but it adds a service to run and monitor, duplicates what Kubernetes DNS provides in Phase 6, and would be removed later.

## Consequences

**Positive**
- Hands-on practice with OAuth2, OIDC and PKCE, with full control over tokens, scopes and claims.
- One less moving part in local development and in Kubernetes, since there is no discovery server.
- Stays inside the Spring ecosystem and the technology baseline from [ADR-0006](0006-technology-baseline.md).

**Negative**
- We own more security code than with Keycloak: user storage, password handling, key management, consent and logout behavior. Mistakes here are security mistakes, so tests and review matter.
- In-memory users and generated signing keys are for development only. Restarting the server invalidates issued tokens until the key is persisted.
- Without discovery, local service addresses are configured by hand, and a service that moves needs a configuration change. This is acceptable at the scale of a handful of services.
- Revisit this decision if user management, social login or multi-tenancy needs grow beyond what is practical to build and maintain here.
