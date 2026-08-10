# DevinAI_exploration

A FastAPI service exposing the auto insurance quote API (real-time risk scoring)
alongside the original `hello_world` endpoint.

## Endpoints

| Method | Path      | Auth                        | Response                       |
|--------|-----------|-----------------------------|--------------------------------|
| POST   | `/quotes` | OAuth 2.0 JWT, `quotes:write` | `201` rated quote            |
| GET    | `/hello`  | none                        | `{"message": "Hello, World!"}` |

## Quote API (`POST /quotes`)

- **Transport.** TLS 1.3 is terminated at the edge; the service returns HSTS,
  `nosniff`, `no-store` and `X-Frame-Options` on every response.
- **Authentication.** OAuth 2.0 bearer tokens (JWT). Signature, `iss`, `aud`,
  `exp`, `iat` and `sub` are verified and the token lifetime must be 15 minutes
  or less.
- **Authorisation (RBAC).** The token must carry the `quotes:write` scope;
  otherwise `403` with an `insufficient_scope` challenge.
- **Validation.** The request body is validated against the published JSON
  Schema (`extra: forbid`, VIN/state/ZIP patterns, numeric bounds, driver age).
  Failures return `400` with a machine-readable `errors[]` array of JSON
  Pointers.
- **Idempotency.** Send `Idempotency-Key` (8–255 chars of `[A-Za-z0-9._:-]`, a
  UUID v4 is recommended). Replays return the stored response with
  `Idempotent-Replay: true`; reuse with a different body returns `409`. Keys are
  scoped to the authenticated principal and retained for 24 hours. The default
  store is in-process — swap `quotes_api.idempotency.store` for Redis (or
  another shared store with atomic set-if-absent) before running more than one
  replica.
- **Errors.** RFC 7807 `application/problem+json`, never containing stack traces
  or PII.
- **Observability.** Structured JSON logs on stdout with an allow-listed field
  set and a correlation id, echoed back as `X-Correlation-Id`. Principal and
  idempotency key values are hashed, never logged in the clear.

### Configuration

| Variable               | Purpose                                             |
|------------------------|-----------------------------------------------------|
| `OAUTH_ISSUER`         | Expected `iss` claim                                 |
| `OAUTH_AUDIENCE`       | Expected `aud` claim                                 |
| `OAUTH_JWT_ALGORITHM`  | `HS256` (default) or an asymmetric alg such as `RS256` |
| `OAUTH_JWT_SECRET`     | Shared secret for HMAC algorithms                    |
| `OAUTH_JWT_PUBLIC_KEY` | PEM public key for `RS*`/`ES*`/`PS*` algorithms       |

### OpenAPI specification

The OpenAPI 3.0 document is generated from the code and committed under
`openapi/`:

```bash
python scripts/export_openapi.py            # regenerate quotes-api.yaml/.json
python scripts/export_openapi.py --check    # CI guard: fail if stale
```

Publish it to the internal developer portal:

```bash
PORTAL_URL=https://portal.internal.example.com/api \
PORTAL_TOKEN=... \
./scripts/publish_openapi.sh
```

### Try it locally

```bash
export OAUTH_JWT_SECRET="$(python -c 'import secrets;print(secrets.token_urlsafe(32))')"
export OAUTH_ISSUER=https://auth.local.example.com/
export OAUTH_AUDIENCE=https://api.local.example.com/quotes
./run_server.sh &

TOKEN=$(python -c 'from quotes_api.auth import mint_access_token; print(mint_access_token(subject="svc-local", scopes=["quotes:write"]))')
curl -X POST http://127.0.0.1:8000/quotes \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: $(python -c 'import uuid;print(uuid.uuid4())')" \
  -H 'Content-Type: application/json' \
  --data @examples/quote-request.json
```

`mint_access_token` is a development helper; production tokens come from the
authorisation server.

Interactive API docs are available at `/docs` (Swagger UI) once the server is running.

## Prerequisites

- Python 3.10+
- `git`

## Clone

```bash
git clone https://github.com/jjc16/DevinAI_exploration.git
cd DevinAI_exploration
```

## Set up

Create a virtual environment and install dependencies:

```bash
python3 -m venv .venv
source .venv/bin/activate        # Windows: .venv\Scripts\activate
pip install -r requirements.txt
```

## Run the server locally

```bash
./run_server.sh
```

This starts the server on `http://127.0.0.1:8000` and verifies it is operable.
Then open http://127.0.0.1:8000/hello in your browser (or the docs at
http://127.0.0.1:8000/docs). Press `Ctrl+C` to stop.

You can override the host/port:

```bash
HOST=0.0.0.0 PORT=9000 ./run_server.sh
```

To run the server directly with uvicorn instead:

```bash
uvicorn app:app --host 127.0.0.1 --port 8000
```

## TypeScript hello world

`hello_world.ts` prints `hello world blueberry`. Compile and run it with Node 18+:

```bash
npx -y -p typescript tsc --strict --outDir dist hello_world.ts
node dist/hello_world.js
```

## Test it

Quick check with `curl` while the server is running:

```bash
curl http://127.0.0.1:8000/hello
# {"message":"Hello, World!"}
```

Run the full test suite (spins up the server, tests the GET call, runs the unit
tests, then spins the server down):

```bash
./run_tests.sh
```

Or run just the unit tests:

```bash
python -m pytest
```
