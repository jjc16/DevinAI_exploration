#!/usr/bin/env bash
# Spin up a copy of the server on localhost and verify operability.
set -euo pipefail

HOST="${HOST:-127.0.0.1}"
PORT="${PORT:-8000}"

cd "$(dirname "$0")"

echo "Starting server on http://${HOST}:${PORT} ..."
uvicorn app:app --host "$HOST" --port "$PORT" &
SERVER_PID=$!

cleanup() {
    echo "Shutting down server (pid ${SERVER_PID}) ..."
    kill "$SERVER_PID" 2>/dev/null || true
    wait "$SERVER_PID" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

# Wait for the server to become operable.
for _ in $(seq 1 30); do
    if curl -sf "http://${HOST}:${PORT}/hello" >/dev/null; then
        echo "Server is operable. GET /hello ->"
        curl -s "http://${HOST}:${PORT}/hello"
        echo
        break
    fi
    sleep 0.5
done

echo "Server running at http://${HOST}:${PORT} (Ctrl+C to stop)."
wait "$SERVER_PID"
