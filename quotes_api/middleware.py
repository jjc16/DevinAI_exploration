"""Correlation ID, access logging and transport security middleware."""

from __future__ import annotations

import hashlib
import re
import time
import uuid

from starlette.middleware.base import BaseHTTPMiddleware
from starlette.requests import Request
from starlette.responses import Response
from starlette.types import ASGIApp

from .logging_config import logger

CORRELATION_HEADER = "X-Correlation-Id"
_CORRELATION_PATTERN = re.compile(r"^[A-Za-z0-9._-]{8,128}$")

# One year, matching the TLS 1.3 termination policy at the edge.
HSTS_VALUE = "max-age=31536000; includeSubDomains; preload"


def hash_identifier(value: str) -> str:
    """Hash an identifier so logs stay correlatable without carrying PII."""

    return hashlib.sha256(value.encode()).hexdigest()[:16]


class CorrelationIdMiddleware(BaseHTTPMiddleware):
    async def dispatch(self, request: Request, call_next) -> Response:
        inbound = request.headers.get(CORRELATION_HEADER, "")
        correlation_id = inbound if _CORRELATION_PATTERN.match(inbound) else str(uuid.uuid4())
        request.state.correlation_id = correlation_id

        started = time.perf_counter()
        response = await call_next(request)
        duration_ms = round((time.perf_counter() - started) * 1000, 2)

        response.headers[CORRELATION_HEADER] = correlation_id
        logger.info(
            "request.completed",
            extra={
                "correlation_id": correlation_id,
                "event": "request.completed",
                "method": request.method,
                "path": request.url.path,
                "status_code": response.status_code,
                "duration_ms": duration_ms,
            },
        )
        return response


class SecurityHeadersMiddleware(BaseHTTPMiddleware):
    """Defence-in-depth headers. TLS 1.3 itself is enforced at the edge."""

    def __init__(self, app: ASGIApp, hsts: str = HSTS_VALUE) -> None:
        super().__init__(app)
        self._hsts = hsts

    async def dispatch(self, request: Request, call_next) -> Response:
        response = await call_next(request)
        response.headers.setdefault("Strict-Transport-Security", self._hsts)
        response.headers.setdefault("X-Content-Type-Options", "nosniff")
        response.headers.setdefault("Cache-Control", "no-store")
        response.headers.setdefault("Referrer-Policy", "no-referrer")
        response.headers.setdefault("X-Frame-Options", "DENY")
        return response
