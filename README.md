# TicketForge

A flash-sale event ticketing platform built as an async-first microservices system. Hundreds of thousands of buyers can hit a sale at once, and the system must never sell the same seat twice.

> **Status:** Phase 1 in progress, foundation and security. The Auth Server, the API Gateway (routing, JWT validation, CORS, correlation IDs), the Event Catalog service and the Angular customer app work end to end. Next: the `v0.1-foundation` tag, then the event-driven purchase flow. See the [roadmap](#roadmap).

## Why this project

TicketForge is a hands-on system design exercise covering the hard parts of high-contention commerce: seat inventory under heavy concurrency, a virtual waiting room, distributed transactions through sagas, reliable messaging with the outbox pattern, and autoscaling on Kubernetes and AWS.

## Architecture at a glance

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

Solid lines are synchronous calls at the edge. Dotted lines are asynchronous messages. Full details are in [docs/architecture.md](docs/architecture.md).

### Principles

- **Async-first.** Services talk to each other through Kafka and RabbitMQ, never through direct calls ([ADR-0004](docs/adr/0004-async-first-communication.md)).
- **Sync only at the edge.** Browser to gateway to one service, local JWT validation, and the payment provider call inside Payment Service.
- **Commands return `202 Accepted`.** The UI follows progress over SSE or WebSocket.
- **Each service owns its data.** No cross-service database access, and local read models replace cross-service lookups.
- **Reliable publishing with the outbox pattern**, starting with Order Service ([ADR-0005](docs/adr/0005-outbox-pattern.md)).

## Tech stack

| Area | Technology |
|---|---|
| Language and runtime | Java 21 |
| Backend | Spring Boot 4.2.0, Spring Cloud 2026.0.0, Spring Security (OAuth2/OIDC) |
| Messaging | Apache Kafka (events and saga commands), RabbitMQ (task queues) |
| Data | PostgreSQL, Redis |
| Frontend | Angular |
| Containers and orchestration | Docker, Kubernetes (Helm, HPA, KEDA) |
| Cloud | AWS (EKS, RDS, ElastiCache, MSK, Amazon MQ, S3, CloudFront) managed with Terraform |
| CI/CD | GitHub Actions, ArgoCD |
| Observability | Micrometer, Prometheus, Grafana, OpenTelemetry, Loki |
| Load testing | k6 or Gatling |

## Services

| Service | Responsibility |
|---|---|
| API Gateway | Routing, JWT validation, CORS, correlation IDs, rate limiting |
| Auth Server | OAuth2/OIDC, roles (customer, organizer, admin) |
| Event Catalog | Events, venues, pricing |
| Inventory | Seats and time-limited seat holds |
| Queue (Waiting Room) | Admits buyers in controlled batches |
| Order | Order lifecycle and the purchase saga |
| Payment | Payment provider integration, refunds |
| Ticket | Ticket and QR code generation |
| Notification | Email and other notifications |

## Repository layout

```
ticketforge/
├── docs/            architecture, ADRs, diagrams, load-test results
├── services/        one folder per microservice
├── libs/            shared event schemas and security config (kept minimal)
├── frontend/        Angular customer and admin apps
├── deploy/          docker, helm, k8s, terraform
├── load-tests/      k6 or Gatling scenarios
└── .github/         CI/CD workflows
```

## Architecture decisions

| ADR | Decision |
|---|---|
| [0001](docs/adr/0001-monorepo.md) | Use a monorepo |
| [0002](docs/adr/0002-kafka-and-rabbitmq-roles.md) | Kafka for events and commands, RabbitMQ for task queues |
| [0003](docs/adr/0003-orchestrated-saga.md) | Orchestrated saga in Order Service |
| [0004](docs/adr/0004-async-first-communication.md) | Async-first inter-service communication |
| [0005](docs/adr/0005-outbox-pattern.md) | Outbox pattern, starting with Order Service |
| [0006](docs/adr/0006-technology-baseline.md) | Java 21, Spring Boot 4.2.0, Spring Cloud 2026.0.0 |
| [0007](docs/adr/0007-auth-server.md) | Spring Authorization Server for identity, no service discovery for now |
| [0008](docs/adr/0008-api-gateway.md) | Reactive API Gateway as the single edge for security, CORS and correlation IDs |
| [0009](docs/adr/0009-event-catalog.md) | Event Catalog: Flyway, event lifecycle, ownership checks and problem+json errors |
| [0010](docs/adr/0010-angular-customer-app.md) | Angular customer app: tokens in the browser, renewal through the login session |

## Roadmap

| Phase | Focus | Weeks |
|---|---|---|
| 0 | Setup and design (done) | 1 |
| 1 | Foundation and security (in progress) | 2-3 |
| 2 | Event-driven purchase flow | 4-8 |
| 3 | Messaging hardening, RabbitMQ and tickets | 9-11 |
| 4 | Flash-sale hardening | 12-14 |
| 5 | Observability | 15 |
| 6 | Containers and Kubernetes | 16-18 |
| 7 | AWS and CI/CD | 19-22 |
| 8 | Polish and stretch goals | 23+ |

### Phase 1 progress

- [x] Docker Compose with Postgres and Redis
- [x] Auth Server: OIDC, three roles, PKCE client for Angular, `roles` claim in access tokens
- [x] API Gateway: routing (Spring Cloud Gateway, WebFlux)
- [x] API Gateway: JWT validation, public catalog reads, admin-only actuator
- [x] API Gateway: CORS for the Angular app
- [x] API Gateway: correlation IDs and structured logging
- [x] Event Catalog Service: events and venues CRUD, Flyway, resource-server security, Testcontainers tests
- [x] Angular shell: login with Authorization Code + PKCE, route guards, event list
- [ ] Tag `v0.1-foundation`

## Running locally

The goal is a single `docker compose up` that starts the full stack. Until then, start the pieces by hand, each in its own terminal, from the repository root:

```bash
docker compose -f deploy/docker/docker-compose.yml up -d   # Postgres and Redis
(cd services/auth-server && ./mvnw spring-boot:run)        # Auth Server on :9000
(cd services/api-gateway && ./mvnw spring-boot:run)        # API Gateway on :8080
(cd services/event-catalog-service && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev)   # Event Catalog on :8081, with sample data
(cd frontend/customer-app && npm ci && npm start)           # Customer app on :4200
```

Then open <http://localhost:4200> and sign in as `organizer`.

| Port | Service |
|---|---|
| 4200 | Customer app (Angular) |
| 8080 | API Gateway, the single entry point for clients |
| 9000 | Auth Server (issuer `http://localhost:9000`) |
| 8081 | Event Catalog |
| 8085 | httpbin, an echo service behind the gateway's `/echo/**` test route (optional) |

Development users are `customer`, `organizer` and `admin`, each with the same password as the username. They are kept in memory, and the signing keys are regenerated on every Auth Server restart, so restarting it invalidates all issued tokens.

### Trying the API

```bash
curl -s localhost:8080/api/events | jq                     # published events, no token needed

docker run --rm -p 8085:80 kennethreitz/httpbin            # optional echo service
TOKEN=$(scripts/get-token.sh customer)                     # Authorization Code + PKCE, needs jq
curl -i 'localhost:8080/echo/anything' -H "Authorization: Bearer $TOKEN"
```

[`scripts/get-token.sh`](scripts/get-token.sh) logs in as a development user and prints an access token, with its claims on stderr. The response carries an `X-Correlation-Id` header that also appears in the gateway log. Set `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs` before starting a service to get JSON logs.

Each service has its own README: [Auth Server](services/auth-server/README.md), [API Gateway](services/api-gateway/README.md), [Event Catalog](services/event-catalog-service/README.md), [Customer app](frontend/customer-app/README.md).

## License

See [LICENSE](LICENSE).
