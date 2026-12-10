# API Gateway

The single entry point for clients. Spring Cloud Gateway on WebFlux and Netty, port **8080**. Design decisions are in [ADR-0008](../../docs/adr/0008-api-gateway.md).

## What it does

| Concern | How |
|---|---|
| Routing | Routes in `application.yaml`; downstream URIs come from environment variables |
| Authentication | OAuth2 resource server: validates JWTs from the Auth Server locally against its JWKS |
| Authorization | Coarse rules only (below); services make the fine-grained decisions |
| CORS | In the security chain, so preflights are answered before authentication |
| Correlation IDs | `CorrelationIdFilter` runs first: reuses a valid `X-Correlation-Id` or generates one, forwards it, returns it, and logs one line per request |

## Routes

| Route id | Path | Forwards to | Notes |
|---|---|---|---|
| `echo` | `/echo/**` | `http://localhost:8085` | Test route to httpbin; `StripPrefix=1` |
| `event-catalog` | `/api/events/**`, `/api/venues/**` | `CATALOG_URI` (default `http://localhost:8081`) | Path unchanged |

List the live routing table with an admin token: `GET /actuator/gateway/routes`.

## Access rules

Checked from top to bottom; the first match wins.

| Path | Rule |
|---|---|
| `/actuator/health/**` | Public |
| `/actuator/**` | `ADMIN` |
| `GET /api/events/**`, `GET /api/venues/**` | Public |
| Everything else | Any valid token |

Roles come from the token's `roles` claim and become `ROLE_<name>` authorities.

## Configuration

| Environment variable | Default | Purpose |
|---|---|---|
| `CATALOG_URI` | `http://localhost:8081` | Event Catalog base URL |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Comma-separated origins allowed to call the API from a browser |
| `LOGGING_STRUCTURED_FORMAT_CONSOLE` | not set (text logs) | Set to `ecs` for JSON logs |

The issuer is fixed at `http://localhost:9000` and must match the token's `iss` claim exactly.

## Run and try it

```bash
cd services/api-gateway && ./mvnw spring-boot:run
```

From the repository root, with the Auth Server and httpbin running:

```bash
TOKEN=$(scripts/get-token.sh)
curl -i 'localhost:8080/echo/anything' -H "Authorization: Bearer $TOKEN"   # 200, X-Correlation-Id header
curl -i 'localhost:8080/echo/anything'                                     # 401
curl -i -X OPTIONS 'localhost:8080/echo/anything' \
  -H 'Origin: http://localhost:4200' -H 'Access-Control-Request-Method: GET' \
  -H 'Access-Control-Request-Headers: authorization'                       # 200, CORS preflight
```

## Things to know

- This service is reactive. Never block (JDBC, `Thread.sleep`, blocking HTTP clients) in filters or handlers: it stalls Netty's event loops.
- Do not rely on the SLF4J MDC here, because a request moves between threads. Pass log fields explicitly, as `CorrelationIdFilter` does.
- Do not add CORS headers in downstream services. The gateway owns CORS.
