"""OAuth 2.0 bearer token authentication and scope-based authorisation.

Access tokens are short-lived JWTs (15 minutes maximum lifetime). Tokens are
verified for signature, issuer, audience, expiry and maximum lifetime before
the ``quotes:write`` scope is enforced.
"""

from __future__ import annotations

import os
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone

import jwt
from fastapi import Request

from .problems import TYPE_FORBIDDEN, TYPE_UNAUTHORIZED, ProblemException

MAX_TOKEN_LIFETIME = timedelta(minutes=15)
REQUIRED_SCOPE = "quotes:write"

DEFAULT_ISSUER = "https://auth.insurance.example.com/"
DEFAULT_AUDIENCE = "https://api.insurance.example.com/quotes"


@dataclass(frozen=True)
class AuthSettings:
    issuer: str
    audience: str
    algorithm: str
    key: str

    @classmethod
    def from_env(cls) -> AuthSettings:
        algorithm = os.getenv("OAUTH_JWT_ALGORITHM", "HS256")
        if algorithm.startswith(("RS", "ES", "PS")):
            key = os.getenv("OAUTH_JWT_PUBLIC_KEY", "")
        else:
            key = os.getenv("OAUTH_JWT_SECRET", "")
        return cls(
            issuer=os.getenv("OAUTH_ISSUER", DEFAULT_ISSUER),
            audience=os.getenv("OAUTH_AUDIENCE", DEFAULT_AUDIENCE),
            algorithm=algorithm,
            key=key,
        )


@dataclass(frozen=True)
class Principal:
    subject: str
    client_id: str | None
    scopes: frozenset[str]


def _unauthorized(detail: str, *, error: str = "invalid_token") -> ProblemException:
    challenge = f'Bearer realm="quotes", error="{error}"'
    return ProblemException(
        status=401,
        title="Unauthorized",
        type_=TYPE_UNAUTHORIZED,
        detail=detail,
        headers={"WWW-Authenticate": challenge},
    )


def _bearer_token(request: Request) -> str:
    header = request.headers.get("authorization")
    if not header:
        raise ProblemException(
            status=401,
            title="Unauthorized",
            type_=TYPE_UNAUTHORIZED,
            detail="An OAuth 2.0 bearer token is required.",
            headers={"WWW-Authenticate": 'Bearer realm="quotes"'},
        )
    scheme, _, token = header.partition(" ")
    if scheme.lower() != "bearer" or not token.strip():
        raise _unauthorized("Authorization header must use the Bearer scheme.")
    return token.strip()


def _scopes(claims: dict) -> frozenset[str]:
    raw = claims.get("scope") or claims.get("scp") or ""
    if isinstance(raw, str):
        return frozenset(raw.split())
    if isinstance(raw, (list, tuple)):
        return frozenset(str(item) for item in raw)
    return frozenset()


def _lifetime_within_policy(claims: dict) -> bool:
    issued_at = claims.get("iat")
    expires_at = claims.get("exp")
    if issued_at is None or expires_at is None:
        return False
    return 0 < (int(expires_at) - int(issued_at)) <= int(MAX_TOKEN_LIFETIME.total_seconds())


def authenticate(request: Request, settings: AuthSettings | None = None) -> Principal:
    """Verify the bearer token and return the authenticated principal."""

    settings = settings or AuthSettings.from_env()
    if not settings.key:
        raise ProblemException(
            status=500,
            title="Internal Server Error",
            type_=TYPE_UNAUTHORIZED,
            detail="Token verification is not configured.",
        )

    token = _bearer_token(request)
    try:
        claims = jwt.decode(
            token,
            settings.key,
            algorithms=[settings.algorithm],
            audience=settings.audience,
            issuer=settings.issuer,
            options={"require": ["exp", "iat", "iss", "aud", "sub"]},
        )
    except jwt.ExpiredSignatureError as exc:
        raise _unauthorized("The access token has expired.") from exc
    except jwt.InvalidTokenError as exc:
        raise _unauthorized("The access token is not valid.") from exc

    if not _lifetime_within_policy(claims):
        raise _unauthorized("Access tokens must be short lived (15 minutes maximum).")

    return Principal(
        subject=str(claims["sub"]),
        client_id=claims.get("client_id"),
        scopes=_scopes(claims),
    )


def authorize(principal: Principal, required_scope: str = REQUIRED_SCOPE) -> None:
    """Enforce RBAC: the principal must carry the required scope."""

    if required_scope not in principal.scopes:
        raise ProblemException(
            status=403,
            title="Forbidden",
            type_=TYPE_FORBIDDEN,
            detail=f"The access token is missing the required scope '{required_scope}'.",
            headers={
                "WWW-Authenticate": (
                    'Bearer realm="quotes", error="insufficient_scope", '
                    f'scope="{required_scope}"'
                )
            },
        )


def mint_access_token(
    *,
    subject: str,
    scopes: list[str],
    settings: AuthSettings | None = None,
    lifetime: timedelta = MAX_TOKEN_LIFETIME,
    client_id: str = "quote-portal",
) -> str:
    """Mint a short-lived token. Intended for local development and tests."""

    settings = settings or AuthSettings.from_env()
    now = datetime.now(timezone.utc)
    claims = {
        "iss": settings.issuer,
        "aud": settings.audience,
        "sub": subject,
        "client_id": client_id,
        "scope": " ".join(scopes),
        "iat": int(now.timestamp()),
        "exp": int((now + lifetime).timestamp()),
    }
    return jwt.encode(claims, settings.key, algorithm=settings.algorithm)
