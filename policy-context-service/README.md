# policy-context-service

Backend service for the user story **"Preload active policy context via Auto Policy Service"**
(USAA mobile add-vehicle flow).

The mobile app calls this service to (1) list the authenticated member's active auto
policies and (2) preload the full policy context for the selected policy before the
add-vehicle flow starts. All policy data is fetched from the **Auto Policy Service via
the API Gateway** — there is no database, cache, or other datastore in this service.

## Endpoints

| Method | Path | Upstream call | Purpose |
| --- | --- | --- | --- |
| GET | `/api/policy-context/active` | `GET {API_GATEWAY_BASE_URL}{AUTO_POLICY_SERVICE_BASE_PATH}/policies?status=active` | Active policy summaries for the authenticated principal |
| GET | `/api/policy-context/:policyId` | `GET {API_GATEWAY_BASE_URL}{AUTO_POLICY_SERVICE_BASE_PATH}/policies/:policyId` | Full policy details to preload add-vehicle context |
| GET | `/healthz` | – | Liveness probe |

See [`openapi/openapi.yaml`](openapi/openapi.yaml) for the full contract, including the
bearer security scheme and the error schema.

## Setup

```bash
nvm use            # Node 18+
npm install
cp .env.example .env
```

## Run

```bash
npm run dev        # ts-node-dev with reload
npm run build && npm start
```

### Sample calls

```bash
TOKEN="eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJtZW1iZXIifQ.sig"

curl -s http://localhost:3000/api/policy-context/active \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Correlation-Id: 8f14e45f-ceea-467a-9a3e-1b0a2d1c5b77"

curl -s http://localhost:3000/api/policy-context/AUTO-1001 \
  -H "Authorization: Bearer $TOKEN"
```

Successful responses:

```json
{ "correlationId": "8f14e45f-...", "policies": [{ "policyId": "AUTO-1001", "status": "active" }] }
{ "correlationId": "8f14e45f-...", "policy": { "policyId": "AUTO-1001", "vehicles": [], "drivers": [] } }
```

## Test

```bash
npm test
npm run lint       # optional
```

Tests use Jest + Supertest and mock the API Gateway with Nock (no real network access:
`nock.disableNetConnect()`), covering successful retrieval, missing/malformed
`Authorization`, 404 → `POLICY_NOT_FOUND`, upstream 5xx → `SERVICE_UNAVAILABLE`
(`retryable: true`), timeout → `GATEWAY_TIMEOUT`, non-conforming payload →
`BAD_UPSTREAM_RESPONSE`, header forwarding assertions, and a governance test that fails
if any DB driver/ORM dependency or DB client code appears in the project.

## Configuration

| Variable | Default | Description |
| --- | --- | --- |
| `API_GATEWAY_BASE_URL` | `http://localhost:8080` | Base URL of the API Gateway |
| `AUTO_POLICY_SERVICE_BASE_PATH` | `/auto-policy-service` | Auto Policy Service base path behind the gateway |
| `REQUEST_TIMEOUT_MS` | `8000` | Upstream Axios timeout |
| `PORT` | `3000` | Local HTTP port |
| `LOG_LEVEL` | `info` | pino level |

Env parsing is centralized in `src/config.ts` (zod) and fails fast on invalid values.

## Error model

Every error response uses one shape, safe for direct frontend consumption:

```json
{
  "type": "https://errors.usaa.com/policy-context/policy-not-found",
  "code": "POLICY_NOT_FOUND",
  "message": "The requested policy could not be found.",
  "correlationId": "8f14e45f-ceea-467a-9a3e-1b0a2d1c5b77",
  "retryable": false
}
```

`retryable` is present and `true` only when a client retry is safe.

| Condition | HTTP | `code` |
| --- | --- | --- |
| Missing/malformed `Authorization` | 401 | `UNAUTHORIZED` |
| Invalid `policyId` | 400 | `BAD_REQUEST` |
| Upstream 401 / 403 | 401 / 403 | `UNAUTHORIZED` / `FORBIDDEN` |
| Upstream 404 | 404 | `POLICY_NOT_FOUND` |
| Upstream 5xx or network failure | 503 | `SERVICE_UNAVAILABLE` (retryable) |
| Upstream timeout (`ECONNABORTED`/`ETIMEDOUT`) | 504 | `GATEWAY_TIMEOUT` (retryable) |
| Non-conforming upstream response | 502 | `BAD_UPSTREAM_RESPONSE` |
| Unexpected internal failure | 500 | `INTERNAL_ERROR` |

Upstream response bodies are never propagated; only mapped codes and static
user-presentable messages are returned.

## Security & governance notes

- **Authentication is enforced upstream.** In production this service sits behind the API
  Gateway, which verifies the JWT. `src/middleware/auth.ts` only checks that
  `Authorization: Bearer <three-segment token>` is present and well-formed — it never
  verifies signatures or trusts claims for authorization decisions.
- **Authorization is never widened.** The inbound `Authorization` header is forwarded
  verbatim to the Auto Policy Service, so only policies entitled to that principal are
  returned. The service adds no filters, principal overrides, or elevated credentials.
- **No direct data access.** No DB drivers, ORMs, or caches are declared in
  `package.json`; `tests/noDatabase.test.ts` enforces this.
- **No new third-party integrations**; the API Gateway is the only egress.
- **Logging** (pino) records method, path, correlation id, and upstream status codes.
  `Authorization`/token fields are redacted and policy payloads are never logged, so no
  tokens or PII reach the logs.
- **Correlation ids** are taken from inbound `X-Correlation-Id` or generated as a UUID v4,
  echoed on the response, included in every log line, and forwarded upstream.
- Upstream calls use a keep-alive agent, an explicit timeout, and one retry for idempotent
  GETs on transient network errors.
