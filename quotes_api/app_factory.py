"""Application factory for the quote API surface."""

from __future__ import annotations

from typing import Any

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.openapi.utils import get_openapi
from starlette.exceptions import HTTPException as StarletteHTTPException

from .auth import DEFAULT_ISSUER, REQUIRED_SCOPE
from .logging_config import configure_logging, logger
from .middleware import CorrelationIdMiddleware, SecurityHeadersMiddleware
from .problems import (
    TYPE_INTERNAL,
    TYPE_VALIDATION,
    ProblemException,
    problem_response,
)
from .router import router

API_VERSION = "1.0.0"

DESCRIPTION = """\
Real-time auto insurance quoting and risk scoring.

**Transport security.** All traffic is served over TLS 1.3 only; plaintext HTTP
is rejected at the edge and HSTS is returned on every response.

**Authentication.** OAuth 2.0 bearer tokens (JWT). Tokens must be short lived
(15 minutes maximum) and carry the `quotes:write` scope.

**Idempotency.** Send an `Idempotency-Key` header to make retries safe; the
stored response is replayed for 24 hours.

**Errors.** All error responses use RFC 7807 `application/problem+json` and
never expose stack traces or internal identifiers.
"""

SECURITY_SCHEMES: dict[str, Any] = {
    "oauth2": {
        "type": "oauth2",
        "description": "OAuth 2.0 client credentials with short-lived (15 minute) JWT access tokens.",
        "flows": {
            "clientCredentials": {
                "tokenUrl": f"{DEFAULT_ISSUER}oauth2/token",
                "scopes": {REQUIRED_SCOPE: "Create quotes"},
            }
        },
    }
}


def _register_exception_handlers(app: FastAPI) -> None:
    @app.exception_handler(ProblemException)
    async def _problem_handler(request: Request, exc: ProblemException):
        return problem_response(
            request,
            status=exc.status,
            title=exc.title,
            type_=exc.type,
            detail=exc.detail,
            headers=exc.headers,
            extensions=exc.extensions,
        )

    @app.exception_handler(RequestValidationError)
    async def _request_validation_handler(request: Request, exc: RequestValidationError):
        errors = [
            {
                "pointer": "/" + "/".join(str(part) for part in error["loc"] if part != "body"),
                "code": error["type"],
                "message": error["msg"],
            }
            for error in exc.errors()
        ]
        return problem_response(
            request,
            status=400,
            title="Invalid Request",
            type_=TYPE_VALIDATION,
            detail="The request failed schema validation.",
            extensions={"errors": errors},
        )

    @app.exception_handler(StarletteHTTPException)
    async def _http_exception_handler(request: Request, exc: StarletteHTTPException):
        return problem_response(
            request,
            status=exc.status_code,
            title=str(exc.detail),
            type_=f"https://problems.insurance.example.com/http-{exc.status_code}",
            headers=dict(getattr(exc, "headers", None) or {}),
        )

    @app.exception_handler(Exception)
    async def _unhandled_handler(request: Request, exc: Exception):
        logger.exception(
            "request.unhandled_error",
            extra={
                "correlation_id": getattr(request.state, "correlation_id", None),
                "event": "request.unhandled_error",
                "path": request.url.path,
                "method": request.method,
                "error_code": type(exc).__name__,
            },
        )
        return problem_response(
            request,
            status=500,
            title="Internal Server Error",
            type_=TYPE_INTERNAL,
            detail="The request could not be processed. Quote the correlation id when reporting.",
        )


def _downgrade_to_oas30(node: Any) -> Any:
    """Rewrite JSON Schema 2020-12 constructs Pydantic emits into OpenAPI 3.0 form.

    ``anyOf: [X, null]`` becomes ``nullable``, ``const`` becomes a single value
    ``enum`` and boolean-valued ``exclusiveMinimum``/``exclusiveMaximum`` pairs
    are folded back into the 3.0 numeric form.
    """

    if isinstance(node, list):
        return [_downgrade_to_oas30(item) for item in node]
    if not isinstance(node, dict):
        return node

    node = {key: _downgrade_to_oas30(value) for key, value in node.items()}
    if "const" in node:
        node["enum"] = [node.pop("const")]
    for bound, limit in (("exclusiveMinimum", "minimum"), ("exclusiveMaximum", "maximum")):
        value = node.get(bound)
        if isinstance(value, (int, float)) and not isinstance(value, bool):
            node[limit] = node.pop(bound)
            node[bound] = True
    variants = node.get("anyOf")
    if isinstance(variants, list) and {"type": "null"} in variants:
        remaining = [variant for variant in variants if variant != {"type": "null"}]
        node.pop("anyOf")
        if len(remaining) == 1:
            node = {**remaining[0], **node}
        elif remaining:
            node["anyOf"] = remaining
        node["nullable"] = True
    return node


def _use_problem_media_type(schema: dict[str, Any]) -> None:
    for operations in schema.get("paths", {}).values():
        for operation in operations.values():
            if not isinstance(operation, dict):
                continue
            for status, response in operation.get("responses", {}).items():
                if not status.isdigit() or int(status) < 400:
                    continue
                content = response.get("content")
                if content and "application/json" in content:
                    content["application/problem+json"] = content.pop("application/json")


def custom_openapi(app: FastAPI) -> dict[str, Any]:
    if app.openapi_schema:
        return app.openapi_schema
    schema = get_openapi(
        title=app.title,
        version=API_VERSION,
        openapi_version="3.0.3",
        description=DESCRIPTION,
        routes=app.routes,
    )
    schema = _downgrade_to_oas30(schema)
    _use_problem_media_type(schema)
    schema["servers"] = [
        {"url": "https://api.insurance.example.com/v1", "description": "Production (TLS 1.3 only)"},
        {"url": "https://api.sandbox.insurance.example.com/v1", "description": "Sandbox"},
    ]
    schema.setdefault("components", {})["securitySchemes"] = SECURITY_SCHEMES
    schema["security"] = [{"oauth2": [REQUIRED_SCOPE]}]
    app.openapi_schema = schema
    return schema


def create_app() -> FastAPI:
    configure_logging()
    app = FastAPI(
        title="Auto Insurance Quote API",
        version=API_VERSION,
        description=DESCRIPTION,
        docs_url="/docs",
        openapi_url="/openapi.json",
    )
    app.add_middleware(SecurityHeadersMiddleware)
    app.add_middleware(CorrelationIdMiddleware)
    app.include_router(router)
    _register_exception_handlers(app)
    app.openapi = lambda: custom_openapi(app)  # type: ignore[method-assign]
    return app
