# Auth Server

OAuth2 and OpenID Connect provider built with Spring Authorization Server, port **9000**, issuer `http://localhost:9000`. Design decisions are in [ADR-0007](../../docs/adr/0007-auth-server.md).

## Clients

| Client id | Type | Grant types | Redirect URI | Notes |
|---|---|---|---|---|
| `angular-spa` | Public (no secret) | Authorization Code | `http://localhost:4200/callback`, `http://localhost:4200/silent-renew.html` | PKCE required, no consent screen, scopes `openid profile` |

Access tokens last 15 minutes. Public clients get no refresh token: the app renews through the login session with `prompt=none` in a hidden iframe ([ADR-0010](../../docs/adr/0010-angular-customer-app.md)).

## Users (development only)

| Username | Password | Roles |
|---|---|---|
| `customer` | `customer` | `CUSTOMER` |
| `organizer` | `organizer` | `ORGANIZER` |
| `admin` | `admin` | `ADMIN`, `ORGANIZER` |

Access tokens carry a `roles` claim with these values, without the `ROLE_` prefix.

## Endpoints

| Endpoint | Purpose |
|---|---|
| `/.well-known/openid-configuration` | Discovery: where every other endpoint is |
| `/oauth2/authorize` | Starts the login (browser) |
| `/oauth2/token` | Exchanges a code for tokens |
| `/oauth2/jwks` | Public signing keys, used by resource servers to validate tokens |
| `/userinfo` | OIDC user info |
| `/login` | Login form |

CORS allows `http://localhost:4200`, because the browser calls the token endpoint directly.

## Run and get a token

```bash
cd services/auth-server && ./mvnw spring-boot:run
```

From the repository root:

```bash
TOKEN=$(scripts/get-token.sh admin)    # claims are printed on stderr
```

## Development limitations

- Users and clients are in memory. They move to `auth_db` later.
- The RSA signing key is generated at startup, so **every restart invalidates all issued tokens**. The key must be persisted before running more than one instance.
- Security debug logging is on (`org.springframework.security: debug`).
