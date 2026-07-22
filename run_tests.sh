#!/usr/bin/env bash
# Run the tests: spin up the server, test a GET call, then spin down the server.
set -euo pipefail

HOST="${HOST:-127.0.0.1}"
PORT="${PORT:-8000}"

cd "$(dirname "$0")"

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

echo "Running unit tests ..."
python -m pytest -q

echo "All tests passed."
