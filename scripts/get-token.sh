#!/usr/bin/env bash
# Gets an access token from the local Auth Server with Authorization Code + PKCE:
# the same flow the Angular app uses, with curl playing the browser.
#
# Usage:
#   scripts/get-token.sh [username] [password]   # defaults: customer, password = username
#   TOKEN=$(scripts/get-token.sh admin)          # token goes to stdout, everything else to stderr
#
# Dev users: customer, organizer, admin. Override AUTH_SERVER, CLIENT_ID or REDIRECT_URI if needed.
set -euo pipefail

AUTH_SERVER="${AUTH_SERVER:-http://localhost:9000}"
CLIENT_ID="${CLIENT_ID:-angular-spa}"
REDIRECT_URI="${REDIRECT_URI:-http://localhost:4200/callback}"
USERNAME="${1:-customer}"
PASSWORD="${2:-$USERNAME}"

log()  { printf '%s\n' "$*" >&2; }
fail() { log "error: $*"; exit 1; }

command -v jq >/dev/null || fail "jq is required (brew install jq)"
curl -fs -o /dev/null "$AUTH_SERVER/oauth2/jwks" || fail "Auth Server is not reachable at $AUTH_SERVER"

# The cookie jar stands in for the browser's cookies: it carries the AUTH_SESSION login session.
JAR=$(mktemp)
trap 'rm -f "$JAR"' EXIT

# 1. PKCE pair: keep the verifier secret, send only its SHA-256 hash (the challenge)
VERIFIER=$(openssl rand -base64 60 | tr -d '\n=+/' | cut -c1-64)
CHALLENGE=$(printf '%s' "$VERIFIER" | openssl dgst -sha256 -binary | openssl base64 | tr '+/' '-_' | tr -d '=')

# 2. Form login: GET the login page for its CSRF token, then POST the credentials with it
CSRF=$(curl -fs -c "$JAR" -b "$JAR" "$AUTH_SERVER/login" \
  | sed -n 's/.*name="_csrf"[^>]*value="\([^"]*\)".*/\1/p' | head -1)
[ -n "$CSRF" ] || fail "no CSRF token found on $AUTH_SERVER/login"

LOGIN_REDIRECT=$(curl -s -o /dev/null -w '%{redirect_url}' -c "$JAR" -b "$JAR" \
  --data-urlencode "username=$USERNAME" \
  --data-urlencode "password=$PASSWORD" \
  --data-urlencode "_csrf=$CSRF" \
  "$AUTH_SERVER/login")
case "$LOGIN_REDIRECT" in
  *error*) fail "login failed for '$USERNAME' (wrong username or password)" ;;
  "")      fail "login was rejected (no redirect; check the CSRF token)" ;;
esac

# 3. Authorize: we're logged in and consent is off, so the server answers with a 302 to the
#    redirect URI carrying ?code=... We read that Location instead of following it to :4200.
CALLBACK=$(curl -s -o /dev/null -w '%{redirect_url}' -c "$JAR" -b "$JAR" -G "$AUTH_SERVER/oauth2/authorize" \
  --data-urlencode "response_type=code" \
  --data-urlencode "client_id=$CLIENT_ID" \
  --data-urlencode "scope=openid profile" \
  --data-urlencode "redirect_uri=$REDIRECT_URI" \
  --data-urlencode "code_challenge=$CHALLENGE" \
  --data-urlencode "code_challenge_method=S256")
CODE=$(printf '%s' "$CALLBACK" | sed -n 's/.*[?&]code=\([^&]*\).*/\1/p')
[ -n "$CODE" ] || fail "no authorization code in the redirect: ${CALLBACK:-<none>}"

# 4. Token exchange: the code plus the verifier proves we're the client that started the flow
RESPONSE=$(curl -s -X POST "$AUTH_SERVER/oauth2/token" \
  --data-urlencode "grant_type=authorization_code" \
  --data-urlencode "client_id=$CLIENT_ID" \
  --data-urlencode "code=$CODE" \
  --data-urlencode "redirect_uri=$REDIRECT_URI" \
  --data-urlencode "code_verifier=$VERIFIER")
TOKEN=$(printf '%s' "$RESPONSE" | jq -r '.access_token // empty')
[ -n "$TOKEN" ] || fail "token request failed: $RESPONSE"

# 5. Show the claims on stderr (base64url payload -> JSON), print only the token on stdout
log "Logged in as '$USERNAME'. Access token claims:"
printf '%s' "$TOKEN" \
  | jq -R 'split(".")[1] | gsub("-";"+") | gsub("_";"/") | . + ("=" * ((4 - length % 4) % 4)) | @base64d | fromjson' >&2
printf '%s\n' "$TOKEN"
