"""Idempotency-Key support.

An idempotency key is scoped to the authenticated principal and the endpoint.
Replaying a key with the same request body returns the stored response; reusing
it with a different body is a conflict. The in-memory store below is safe for a
single process only and is meant to be swapped for Redis (or another shared
store with atomic set-if-absent semantics) in production deployments.
"""

from __future__ import annotations

import hashlib
import threading
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from typing import Any

DEFAULT_TTL = timedelta(hours=24)
KEY_MAX_LENGTH = 255


@dataclass
class IdempotencyRecord:
    fingerprint: str
    expires_at: datetime
    status_code: int | None = None
    response_body: dict[str, Any] | None = None

    @property
    def completed(self) -> bool:
        return self.response_body is not None


class IdempotencyConflict(Exception):
    """The key was reused with a different request body."""


class IdempotencyInProgress(Exception):
    """The key is currently being processed by another request."""


def fingerprint(principal_subject: str, path: str, raw_body: bytes) -> str:
    digest = hashlib.sha256()
    digest.update(principal_subject.encode())
    digest.update(b"\x00")
    digest.update(path.encode())
    digest.update(b"\x00")
    digest.update(raw_body)
    return digest.hexdigest()


class IdempotencyStore:
    def __init__(self, ttl: timedelta = DEFAULT_TTL) -> None:
        self._ttl = ttl
        self._lock = threading.Lock()
        self._records: dict[tuple[str, str], IdempotencyRecord] = {}

    def _purge_expired(self, now: datetime) -> None:
        expired = [key for key, record in self._records.items() if record.expires_at <= now]
        for key in expired:
            del self._records[key]

    def begin(
        self, principal_subject: str, key: str, request_fingerprint: str
    ) -> IdempotencyRecord | None:
        """Reserve the key, or return the stored record for a replayed request.

        Returns ``None`` when the caller owns the reservation and must process
        the request.
        """

        now = datetime.now(timezone.utc)
        with self._lock:
            self._purge_expired(now)
            store_key = (principal_subject, key)
            existing = self._records.get(store_key)
            if existing is None:
                self._records[store_key] = IdempotencyRecord(
                    fingerprint=request_fingerprint, expires_at=now + self._ttl
                )
                return None
            if existing.fingerprint != request_fingerprint:
                raise IdempotencyConflict(key)
            if not existing.completed:
                raise IdempotencyInProgress(key)
            return existing

    def complete(
        self,
        principal_subject: str,
        key: str,
        *,
        status_code: int,
        response_body: dict[str, Any],
    ) -> None:
        with self._lock:
            record = self._records.get((principal_subject, key))
            if record is None:
                return
            record.status_code = status_code
            record.response_body = response_body

    def release(self, principal_subject: str, key: str) -> None:
        """Drop an uncompleted reservation so the caller may retry."""

        with self._lock:
            record = self._records.get((principal_subject, key))
            if record is not None and not record.completed:
                del self._records[(principal_subject, key)]

    def clear(self) -> None:
        with self._lock:
            self._records.clear()


store = IdempotencyStore()
