# EV Risk Model Stub

Framework stub for future electric vehicle risk models. It accepts risk model output from
**external** (vendor) and **internal** (carrier) models over REST, and exposes an **aggregation**
layer that combines them into a single assessment.

Only the framework is implemented: model adapters and aggregation strategies are abstract classes
with `TODO` hooks, and endpoints whose behaviour is still pending answer `501 Not Implemented`
instead of returning a placeholder score.

## Build and run

```bash
mvn verify                                  # compile + unit tests
mvn spring-boot:run                         # http://localhost:8080
```

Configuration (`src/main/resources/application.yml`) expects an OAuth2 authorization server:

| Variable         | Purpose                                   |
| ---------------- | ----------------------------------------- |
| `OAUTH_JWKS_URI` | JWKS endpoint used to validate access tokens |
| `OAUTH_AUDIENCE` | expected `aud` claim (default `ev-risk-api`) |

## API

| Method | Path                                          | Required scope               |
| ------ | --------------------------------------------- | ---------------------------- |
| POST   | `/api/v1/ev-risk/external/submissions`        | `ev-risk.submit.external`    |
| POST   | `/api/v1/ev-risk/internal/submissions`        | `ev-risk.submit.internal`    |
| GET    | `/api/v1/ev-risk/assessments/{vinToken}`      | `ev-risk.assessment.read`    |

OpenAPI: `/v3/api-docs`, Swagger UI: `/swagger-ui.html` (disable with `ev-risk.api.docs-enabled=false`
in production). Errors are RFC 9457 problem documents.

## Extension points

| Concern                | Abstraction                                                             |
| ---------------------- | ----------------------------------------------------------------------- |
| Model integration      | `RiskModelAdapter`, `AbstractExternalRiskModelAdapter`, `AbstractInternalRiskModelAdapter` |
| Model resolution       | `RiskModelAdapterFactory`, `SpringRiskModelAdapterFactory` (factory pattern over adapter beans) |
| Ingestion pipeline     | `AbstractRiskModelIngestionService` (template method: resolve, validate, dedupe, redact, persist, audit) |
| Aggregation            | `RiskAggregationStrategy`, `AbstractRiskAggregationStrategy` (strategy pattern), `AbstractRiskAggregationService` |
| Persistence            | `RiskSubmissionStore`                                                    |
| Audit                  | `AuditTrailPublisher`, `AbstractAuditTrailPublisher`                     |
| Privacy                | `PiiRedactor`, `AbstractPiiRedactor`                                     |

Adding a model means adding one adapter bean; the API, security and aggregation layers are
untouched. Every stub bean in `StubDefaultsConfiguration` is `@ConditionalOnMissingBean`, so a real
implementation registered by an integrating module replaces it without further wiring.

## Security controls

- OAuth2 resource server (JWT bearer), stateless sessions, CSRF disabled, CORS denied.
- Scope based authorization per endpoint (`@PreAuthorize`), submit and read separated.
- Bean validation on every field, strict patterns, unknown JSON properties rejected.
- Per client token bucket rate limiting (`RateLimitFilter`) - single instance only, replace with the
  shared gateway limiter before production.
- Security response headers (HSTS, `X-Content-Type-Options`, frame deny); errors never echo payloads.

## Data governance

- Only pseudonymized identifiers are accepted: `vinToken`/`policyToken` must match `tok_...`, so a raw
  VIN or policy number is a `400`, not a privacy incident.
- Every submission, rejection and aggregation emits an `AuditEvent` with actor, correlation id,
  outcome and non sensitive attributes only.
- Data minimization before storage via `PiiRedactor`; retention window configured by
  `ev-risk.retention.raw-submission-days`.
- Audit sink is currently the application log - swap for an append only (WORM) sink before production.

## Known gaps before production use

- No concrete model adapters, aggregation strategies or persistence tier.
- In process rate limiter and log based audit sink are placeholders.
- Vendor attestation (JWS verification), MRM approval lookup and freshness policy are abstract hooks.
