"""RFC 7807 problem details responses.

Problem bodies never contain stack traces, upstream error text or PII.
"""

from __future__ import annotations

from typing import Any

from fastapi import Request
from fastapi.responses import JSONResponse

PROBLEM_CONTENT_TYPE = "application/problem+json"

BASE_TYPE = "https://problems.insurance.example.com"

TYPE_VALIDATION = f"{BASE_TYPE}/validation-error"
TYPE_UNAUTHORIZED = f"{BASE_TYPE}/unauthorized"
TYPE_FORBIDDEN = f"{BASE_TYPE}/forbidden"
TYPE_IDEMPOTENCY_CONFLICT = f"{BASE_TYPE}/idempotency-key-conflict"
TYPE_IDEMPOTENCY_IN_PROGRESS = f"{BASE_TYPE}/idempotency-key-in-progress"
TYPE_UNSUPPORTED_MEDIA_TYPE = f"{BASE_TYPE}/unsupported-media-type"
TYPE_INTERNAL = f"{BASE_TYPE}/internal-error"


class ProblemException(Exception):
    """Raised to return an RFC 7807 problem response."""

    def __init__(
        self,
        *,
        status: int,
        title: str,
        type_: str,
        detail: str | None = None,
        headers: dict[str, str] | None = None,
        extensions: dict[str, Any] | None = None,
    ) -> None:
        super().__init__(title)
        self.status = status
        self.title = title
        self.type = type_
        self.detail = detail
        self.headers = headers or {}
        self.extensions = extensions or {}


def problem_response(
    request: Request,
    *,
    status: int,
    title: str,
    type_: str,
    detail: str | None = None,
    headers: dict[str, str] | None = None,
    extensions: dict[str, Any] | None = None,
) -> JSONResponse:
    body: dict[str, Any] = {
        "type": type_,
        "title": title,
        "status": status,
        "instance": request.url.path,
    }
    if detail is not None:
        body["detail"] = detail
    correlation_id = getattr(request.state, "correlation_id", None)
    if correlation_id:
        body["correlationId"] = correlation_id
    body.update(extensions or {})

    response_headers = dict(headers or {})
    if correlation_id:
        response_headers.setdefault("X-Correlation-Id", correlation_id)
    return JSONResponse(
        status_code=status,
        content=body,
        headers=response_headers,
        media_type=PROBLEM_CONTENT_TYPE,
    )
