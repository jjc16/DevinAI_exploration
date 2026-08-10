#!/usr/bin/env bash
# Run the tests: spin up the server, test a GET call, then spin down the server.
set -euo pipefail

HOST="${HOST:-127.0.0.1}"
PORT="${PORT:-8000}"

cd "$(dirname "$0")"

# Local-only OAuth settings so the smoke test can mint a short-lived token.
export OAUTH_ISSUER="${OAUTH_ISSUER:-https://auth.local.example.com/}"
export OAUTH_AUDIENCE="${OAUTH_AUDIENCE:-https://api.local.example.com/quotes}"
export OAUTH_JWT_ALGORITHM="${OAUTH_JWT_ALGORITHM:-HS256}"
export OAUTH_JWT_SECRET="${OAUTH_JWT_SECRET:-$(python -c 'import secrets;print(secrets.token_urlsafe(32))')}"

echo "Spinning up server on http://${HOST}:${PORT} ..."
uvicorn app:app --host "$HOST" --port "$PORT" &
SERVER_PID=$!

cleanup() {
    echo "Spinning down server (pid ${SERVER_PID}) ..."
    kill "$SERVER_PID" 2>/dev/null || true
    wait "$SERVER_PID" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

# Wait for the server to be ready.
ready=0
for _ in $(seq 1 30); do
    if curl -sf "http://${HOST}:${PORT}/hello" >/dev/null; then
        ready=1
        break
    fi
    sleep 0.5
done

if [ "$ready" -ne 1 ]; then
    echo "Server did not become ready in time." >&2
    exit 1
fi

echo "Testing GET /hello ..."
RESPONSE="$(curl -s "http://${HOST}:${PORT}/hello")"
echo "Response: ${RESPONSE}"

EXPECTED='{"message":"Hello, World!"}'
if [ "$RESPONSE" != "$EXPECTED" ]; then
    echo "Unexpected response. Expected ${EXPECTED}" >&2
    exit 1
fi

echo "Smoke testing POST /quotes ..."
TOKEN="$(python -c 'from quotes_api.auth import mint_access_token; print(mint_access_token(subject="svc-smoke", scopes=["quotes:write"]))')"
IDEMPOTENCY_KEY="$(python -c 'import uuid;print(uuid.uuid4())')"
QUOTE_STATUS="$(curl -s -o /tmp/quote.json -w '%{http_code}' \
    -X POST "http://${HOST}:${PORT}/quotes" \
    -H "Authorization: Bearer ${TOKEN}" \
    -H "Idempotency-Key: ${IDEMPOTENCY_KEY}" \
    -H 'Content-Type: application/json' \
    --data @examples/quote-request.json)"
if [ "$QUOTE_STATUS" != "201" ]; then
    echo "Expected 201 from POST /quotes, got ${QUOTE_STATUS}: $(cat /tmp/quote.json)" >&2
    exit 1
fi
echo "Quote created: $(cat /tmp/quote.json)"

echo "Verifying the request is unauthenticated-safe ..."
UNAUTH_STATUS="$(curl -s -o /dev/null -w '%{http_code}' -X POST "http://${HOST}:${PORT}/quotes" \
    -H 'Content-Type: application/json' --data @examples/quote-request.json)"
if [ "$UNAUTH_STATUS" != "401" ]; then
    echo "Expected 401 without a token, got ${UNAUTH_STATUS}" >&2
    exit 1
fi

echo "Running unit tests ..."
python -m pytest -q

echo "All tests passed."
