"""POST /quotes: authenticated, idempotent, real-time risk scoring endpoint."""

from __future__ import annotations

import json
import re
import uuid
from typing import Any

from fastapi import APIRouter, Header, Request, Response
from fastapi.responses import JSONResponse
from pydantic import ValidationError

from . import idempotency, rating
from .auth import REQUIRED_SCOPE, authenticate, authorize
from .idempotency import (
    KEY_MAX_LENGTH,
    IdempotencyConflict,
    IdempotencyInProgress,
)
from .logging_config import logger
from .middleware import hash_identifier
from .models import Problem, QuoteRequest, QuoteResponse, ValidationProblem
from .problems import (
    TYPE_IDEMPOTENCY_CONFLICT,
    TYPE_IDEMPOTENCY_IN_PROGRESS,
    TYPE_UNSUPPORTED_MEDIA_TYPE,
    TYPE_VALIDATION,
    ProblemException,
)

MAX_BODY_BYTES = 64 * 1024
IDEMPOTENCY_KEY_PATTERN = re.compile(rf"^[A-Za-z0-9._:-]{{8,{KEY_MAX_LENGTH}}}$")

router = APIRouter(tags=["quotes"])

_PROBLEM_RESPONSES: dict[int | str, dict[str, Any]] = {
    201: {
        "description": "Quote rated",
        "headers": {
            "Location": {"schema": {"type": "string"}, "description": "URI of the created quote"},
            "X-Correlation-Id": {"schema": {"type": "string"}, "description": "Correlation id"},
            "Idempotent-Replay": {
                "schema": {"type": "string", "enum": ["true"]},
                "description": "Present when the response was replayed for a repeated Idempotency-Key",
            },
        },
    },
    400: {"description": "Invalid request body", "model": ValidationProblem},
    401: {"description": "Missing or invalid access token", "model": Problem},
    403: {"description": "Access token lacks the quotes:write scope", "model": Problem},
    409: {"description": "Idempotency key reused with a different payload", "model": Problem},
    413: {"description": "Request body too large", "model": Problem},
    415: {"description": "Unsupported media type", "model": Problem},
    422: {"description": "Semantically invalid request", "model": ValidationProblem},
}


def _pointer(location: tuple[Any, ...]) -> str:
    parts = [str(part) for part in location if part != "body"]
    return "/" + "/".join(parts) if parts else "/"


def _validation_errors(exc: ValidationError) -> list[dict[str, str]]:
    return [
        {
            "pointer": _pointer(error["loc"]),
            "code": error["type"],
            "message": error["msg"],
        }
        for error in exc.errors()
    ]


def _validate_idempotency_key(key: str) -> None:
    if not IDEMPOTENCY_KEY_PATTERN.match(key):
        raise ProblemException(
            status=400,
            title="Invalid Idempotency-Key",
            type_=TYPE_VALIDATION,
            detail=(
                "Idempotency-Key must be 8-255 characters of [A-Za-z0-9._:-]; "
                "a UUID v4 is recommended."
            ),
        )


@router.post(
    "/quotes",
    response_model=QuoteResponse,
    status_code=201,
    summary="Create an auto insurance quote",
    operation_id="createQuote",
    responses=_PROBLEM_RESPONSES,
    openapi_extra={"security": [{"oauth2": [REQUIRED_SCOPE]}]},
)
async def create_quote(
    request: Request,
    response: Response,
    idempotency_key: str | None = Header(
        default=None,
        alias="Idempotency-Key",
        description="Client generated key that makes retries safe for 24 hours.",
    ),
) -> Any:
    principal = authenticate(request)
    authorize(principal, REQUIRED_SCOPE)

    correlation_id = getattr(request.state, "correlation_id", str(uuid.uuid4()))
    principal_hash = hash_identifier(principal.subject)

    content_type = request.headers.get("content-type", "")
    if content_type and content_type.split(";")[0].strip().lower() != "application/json":
        raise ProblemException(
            status=415,
            title="Unsupported Media Type",
            type_=TYPE_UNSUPPORTED_MEDIA_TYPE,
            detail="Request body must be application/json.",
        )

    raw_body = await request.body()
    if len(raw_body) > MAX_BODY_BYTES:
        raise ProblemException(
            status=413,
            title="Payload Too Large",
            type_=TYPE_VALIDATION,
            detail=f"Request body must not exceed {MAX_BODY_BYTES} bytes.",
        )

    reserved_key: str | None = None
    if idempotency_key is not None:
        _validate_idempotency_key(idempotency_key)
        request_fingerprint = idempotency.fingerprint(
            principal.subject, request.url.path, raw_body
        )
        try:
            stored = idempotency.store.begin(
                principal.subject, idempotency_key, request_fingerprint
            )
        except IdempotencyConflict as exc:
            raise ProblemException(
                status=409,
                title="Idempotency Key Conflict",
                type_=TYPE_IDEMPOTENCY_CONFLICT,
                detail="This Idempotency-Key was already used with a different request body.",
            ) from exc
        except IdempotencyInProgress as exc:
            raise ProblemException(
                status=409,
                title="Request In Progress",
                type_=TYPE_IDEMPOTENCY_IN_PROGRESS,
                detail="A request with this Idempotency-Key is still being processed.",
                headers={"Retry-After": "1"},
            ) from exc

        if stored is not None and stored.response_body is not None:
            logger.info(
                "quote.idempotent_replay",
                extra={
                    "correlation_id": correlation_id,
                    "event": "quote.idempotent_replay",
                    "principal_hash": principal_hash,
                    "client_id": principal.client_id,
                    "idempotency_key_hash": hash_identifier(idempotency_key),
                    "quote_id": stored.response_body.get("quote_id"),
                },
            )
            return JSONResponse(
                status_code=stored.status_code or 201,
                content=stored.response_body,
                headers={"Idempotent-Replay": "true"},
            )
        reserved_key = idempotency_key

    try:
        try:
            payload = json.loads(raw_body)
        except (json.JSONDecodeError, UnicodeDecodeError) as exc:
            raise ProblemException(
                status=400,
                title="Malformed JSON",
                type_=TYPE_VALIDATION,
                detail="Request body is not valid JSON.",
                extensions={"errors": []},
            ) from exc

        try:
            quote_request = QuoteRequest.model_validate(payload)
        except ValidationError as exc:
            errors = _validation_errors(exc)
            logger.info(
                "quote.validation_failed",
                extra={
                    "correlation_id": correlation_id,
                    "event": "quote.validation_failed",
                    "principal_hash": principal_hash,
                    "error_code": "validation_error",
                    "validation_error_count": len(errors),
                },
            )
            raise ProblemException(
                status=400,
                title="Invalid Request Body",
                type_=TYPE_VALIDATION,
                detail="The request body failed schema validation.",
                extensions={"errors": errors},
            ) from exc

        quote = rating.rate(quote_request, f"qt_{uuid.uuid4().hex}", correlation_id)
        body = json.loads(quote.model_dump_json())
    except Exception:
        if reserved_key is not None:
            idempotency.store.release(principal.subject, reserved_key)
        raise

    if reserved_key is not None:
        idempotency.store.complete(
            principal.subject, reserved_key, status_code=201, response_body=body
        )

    logger.info(
        "quote.created",
        extra={
            "correlation_id": correlation_id,
            "event": "quote.created",
            "principal_hash": principal_hash,
            "client_id": principal.client_id,
            "quote_id": quote.quote_id,
            "idempotency_key_hash": (
                hash_identifier(reserved_key) if reserved_key is not None else None
            ),
        },
    )
    response.status_code = 201
    response.headers["Location"] = f"/quotes/{quote.quote_id}"
    return quote
