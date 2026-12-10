# ADR-0008: Reactive API Gateway as the single edge for security, CORS and correlation IDs

- Status: Accepted
- Date: 2026-12-10

## Context

Every client request enters TicketForge through one API Gateway. The gateway needs to route to services found by static hostnames ([ADR-0007](0007-auth-server.md)), reject requests without a valid token before they reach a service, let the Angular app call the API from another origin, and give every request an ID that can be followed through the logs of every service.

Spring Cloud Gateway now comes in two flavors: the original reactive one on WebFlux and Netty, and a servlet one on Spring MVC. Later phases need gateway rate limiting backed by Redis (Phase 4) and long-lived SSE or WebSocket connections for the waiting room.

## Decision

**Reactive gateway.** Use `spring-cloud-starter-gateway-server-webflux` on port 8080. Routes live in `application.yaml` under `spring.cloud.gateway.server.webflux.routes`, with downstream URIs from environment variables (for example `CATALOG_URI`). Services own their `/api/<resource>` paths and the gateway forwards them unchanged.

**JWT validation at the gateway and in every service.** The gateway is an OAuth2 resource server that trusts the issuer `http://localhost:9000` and maps the token's `roles` claim to `ROLE_` authorities. It makes coarse decisions only:

- `/actuator/health/**` is public, for container health checks
- other `/actuator/**` endpoints need `ADMIN`
- `GET /api/events/**` and `GET /api/venues/**` are public, for browsing
- everything else needs a valid token

The `Authorization` header is forwarded unchanged. Each service validates the token again and makes the fine-grained decisions, such as whether an organizer owns an event (defense in depth). CSRF protection is off because clients send bearer tokens in a header, not cookies.

**CORS only at the gateway.** CORS is configured in the Spring Security chain (`.cors()` with a reactive `CorsConfigurationSource`), so preflight requests are answered before authentication. Allowed origins come from `CORS_ALLOWED_ORIGINS`. Allowed and exposed headers are listed explicitly, and credentials (cookies) are not allowed. Downstream services do not configure CORS. A `DedupeResponseHeader` default filter removes duplicate CORS headers if a downstream service adds them anyway.

**Correlation IDs at the edge.** A `WebFilter` with the highest precedence runs before Spring Security. It reuses an incoming `X-Correlation-Id` if it matches `[A-Za-z0-9-]{8,64}`, otherwise generates a UUID, forwards it downstream, returns it in the response, and writes one access-log line per request with the ID as a structured key-value. Services put the ID in their logs and, from Phase 3, in the `correlationId` field of the message envelope.

**Structured logging by configuration.** Logs are plain text locally. Containers set `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs` to emit JSON with no code change.

## Alternatives considered

- **Servlet gateway (Spring MVC with virtual threads).** Simpler blocking code and the same model as the other services, but rate limiting needs extra libraries, and holding many long-lived SSE connections suits the reactive model better.
- **Gateway only validates tokens, services trust it.** Less work per service, but any path around the gateway (another pod in the cluster, a misrouted request) would reach services unprotected.
- **CORS in each service.** Duplicated configuration, and two layers adding headers produce duplicate `Access-Control-Allow-Origin` values that browsers reject.
- **Correlation ID in a gateway `GlobalFilter`.** Runs only for routed requests after security, so 401, 403 and 404 responses would have no ID.
- **Wait for OpenTelemetry trace IDs (Phase 5).** Tracing will add timings and spans, but logs need a shared ID from the first service onwards. The correlation ID can later be aligned with the trace ID.

## Consequences

**Positive**
- One place to configure edge concerns: routing, authentication, CORS, request IDs, and rate limiting in Phase 4.
- Every request, including rejected ones, can be found in the logs by one ID that the client also sees.
- Moving to containers, Kubernetes or AWS changes environment variables, not code.

**Negative**
- The gateway uses the reactive programming model while the other services do not. Blocking calls in the gateway stall Netty event loops, and the SLF4J MDC cannot be relied on, so log fields are passed explicitly.
- Tokens are validated twice per request, which is a small CPU cost.
- Clients can choose their own correlation ID within the allowed pattern, so it identifies a request for debugging but proves nothing about who sent it.
