"""Structured JSON logging with correlation IDs and no PII.

Only allow-listed, non-identifying fields are emitted. Request bodies, tokens
and headers are never logged.
"""

from __future__ import annotations

import json
import logging
import sys
from datetime import datetime, timezone
from typing import Any

SERVICE_NAME = "quote-api"

_ALLOWED_EXTRA_FIELDS = frozenset(
    {
        "correlation_id",
        "event",
        "method",
        "path",
        "status_code",
        "duration_ms",
        "client_id",
        "principal_hash",
        "idempotency_key_hash",
        "quote_id",
        "error_code",
        "validation_error_count",
    }
)


class JsonFormatter(logging.Formatter):
    def format(self, record: logging.LogRecord) -> str:
        payload: dict[str, Any] = {
            "timestamp": datetime.fromtimestamp(record.created, tz=timezone.utc).isoformat(),
            "level": record.levelname,
            "logger": record.name,
            "service": SERVICE_NAME,
            "message": record.getMessage(),
        }
        for field in _ALLOWED_EXTRA_FIELDS:
            value = getattr(record, field, None)
            if value is not None:
                payload[field] = value
        return json.dumps(payload, separators=(",", ":"))


def configure_logging(level: int = logging.INFO) -> logging.Logger:
    handler = logging.StreamHandler(sys.stdout)
    handler.setFormatter(JsonFormatter())
    root = logging.getLogger()
    root.handlers = [handler]
    root.setLevel(level)
    return logging.getLogger(SERVICE_NAME)


logger = logging.getLogger(SERVICE_NAME)
