# Event Catalog Service

Venues and events. Spring MVC on virtual threads, port **8081**, database `catalog_db`. Design decisions are in [ADR-0009](../../docs/adr/0009-event-catalog.md).

## API

| Method and path | Who | Notes |
|---|---|---|
| `GET /api/events`, `GET /api/events/{id}` | Everyone | Published events; the list leaves out finished ones |
| `GET /api/events/mine`, `GET /api/events/mine/{id}` | Organizer, admin | The list shows your own events in any status |
| `POST /api/events` | Organizer, admin | Creates a draft |
| `PUT /api/events/{id}` | Owner, admin | Drafts only; send the `version` you read |
| `POST /api/events/{id}/publish` | Owner, admin | Draft to published |
| `POST /api/events/{id}/cancel` | Owner, admin | Draft or published to cancelled |
| `DELETE /api/events/{id}` | Owner, admin | Drafts only |
| `GET /api/venues`, `GET /api/venues/{id}` | Everyone | |
| `POST /api/venues`, `PUT` and `DELETE /api/venues/{id}` | Admin | A venue that events use cannot be deleted |

Lists take `page` (from 0) and `size` (1 to 100). Errors are `application/problem+json`: 400 invalid input, 401 no valid token, 403 wrong role, 404 not found or not yours, 409 wrong status, outdated version or venue in use. 401 and 403 responses have no body.

## Configuration

| Environment variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/catalog_db` |
| `DB_USERNAME`, `DB_PASSWORD` | `ticketforge` |
| `AUTH_ISSUER_URI` | `http://localhost:9000` |

## Run, try and test

```bash
docker compose -f deploy/docker/docker-compose.yml up -d
(cd services/event-catalog-service && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev)   # dev adds sample data
(cd services/event-catalog-service && ./mvnw test)                                             # needs Docker
```

With the Auth Server and gateway running too:

```bash
TOKEN=$(scripts/get-token.sh organizer)
curl -s localhost:8080/api/events/mine -H "Authorization: Bearer $TOKEN" | jq
curl -s -X POST localhost:8080/api/events -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"venueId":"22222222-2222-2222-2222-222222222222","title":"My Show","startsAt":"2027-05-01T20:00:00Z","endsAt":"2027-05-01T22:00:00Z"}' | jq
```
