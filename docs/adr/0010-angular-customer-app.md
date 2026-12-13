# ADR-0010: Angular customer app with tokens in the browser and renewal through the login session

- Status: Accepted
- Date: 2026-12-12

## Context

Customers need a web app to browse events, sign in and later buy tickets. It is a public OAuth2 client, so it cannot keep a secret. Spring Authorization Server does not issue refresh tokens to public clients, and access tokens last 15 minutes, which is shorter than a checkout can take.

## Decision

- **Angular 21 (LTS)** in `frontend/customer-app`, with standalone components and signals. The admin app will be a separate project.
- **`angular-auth-oidc-client`** handles Authorization Code with PKCE. Only `AuthService` uses the library directly.
- **Renewal without a refresh token.** A minute before the token expires, a hidden iframe asks the Auth Server for a new code with `prompt=none`. This works while the login session there is alive.
- **Tokens stay in `sessionStorage`**, so they last for one browser tab and survive a reload.
- **The token goes only to the gateway.** If the gateway answers 401, the app drops the token and repeats a read without it, so public pages keep working.
- **Route guards are for convenience.** They decide what the user sees. The services enforce access.
- **Error pages show the correlation ID**, which leads straight to the matching log lines.

## Alternatives considered

- **Backend for frontend (BFF).** The gateway keeps the tokens and the browser holds only an HttpOnly cookie. This is safer, because a script injected into the page cannot read the token, but it adds server-side sessions and CSRF protection to the gateway. It is the natural upgrade if the app handles more sensitive data.
- **Tokens in memory only.** Harder to steal, but every reload needs a renewal first.
- **Angular 22.** Newer, but it needs a newer Node.js version than the one in use.

## Consequences

**Positive**
- Users stay signed in during a long checkout without a long-lived token in the browser.
- Events can be browsed while the Auth Server is down.

**Negative**
- Injected scripts (XSS) could read the access token. Angular escapes output by default, and the token expires after 15 minutes.
- A new tab starts signed out, although signing in there needs no password while the login session is alive.
- Renewal needs the app and the Auth Server on the same site. `localhost` with different ports qualifies. In AWS they must share a domain, for example `app.` and `auth.` subdomains.
