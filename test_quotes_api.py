import json
import logging
from datetime import timedelta

import jwt
import pytest
from fastapi.testclient import TestClient

from app import app
from quotes_api import idempotency
from quotes_api.auth import AuthSettings, mint_access_token

SETTINGS = AuthSettings(
    issuer="https://auth.test.example.com/",
    audience="https://api.test.example.com/quotes",
    algorithm="HS256",
    key="test-signing-secret-000000000000000",
)


@pytest.fixture(autouse=True)
def _env(monkeypatch):
    monkeypatch.setenv("OAUTH_ISSUER", SETTINGS.issuer)
    monkeypatch.setenv("OAUTH_AUDIENCE", SETTINGS.audience)
    monkeypatch.setenv("OAUTH_JWT_ALGORITHM", SETTINGS.algorithm)
    monkeypatch.setenv("OAUTH_JWT_SECRET", SETTINGS.key)
    idempotency.store.clear()
    yield
    idempotency.store.clear()


@pytest.fixture
def client():
    return TestClient(app)


def token(scopes=("quotes:write",), **kwargs):
    return mint_access_token(
        subject="svc-quote-portal", scopes=list(scopes), settings=SETTINGS, **kwargs
    )


def auth_headers(**kwargs):
    return {"Authorization": f"Bearer {token(**kwargs)}"}


def valid_payload(**overrides):
    payload = {
        "product": "auto",
        "effective_date": "2026-09-01",
        "garaging_state": "TX",
        "garaging_postal_code": "78701",
        "vehicles": [
            {
                "vin": "1HGCM82633A004352",
                "year": 2019,
                "make": "Honda",
                "model": "Accord",
                "annual_mileage": 14000,
                "use_type": "commute",
            }
        ],
        "drivers": [
            {
                "driver_reference": "drv-001",
                "birth_date": "1990-04-12",
                "licence_state": "TX",
                "licence_years": 12,
                "at_fault_accidents_5y": 0,
                "violations_5y": 1,
            }
        ],
        "coverage": {"level": "standard", "deductible": 1000, "liability_limit": 100000},
    }
    payload.update(overrides)
    return payload


def test_hello_still_works(client):
    response = client.get("/hello")
    assert response.status_code == 200
    assert response.json() == {"message": "Hello, World!"}


def test_create_quote_success(client):
    response = client.post("/quotes", json=valid_payload(), headers=auth_headers())
    assert response.status_code == 201
    body = response.json()
    assert body["status"] == "rated"
    assert body["quote_id"].startswith("qt_")
    assert body["premium_annual_cents"] > 0
    assert 0.3 <= body["risk_score"] <= 5.0
    assert response.headers["X-Correlation-Id"] == body["correlation_id"]
    assert response.headers["Location"] == f"/quotes/{body['quote_id']}"
    assert response.headers["Strict-Transport-Security"].startswith("max-age=")


def test_correlation_id_is_echoed(client):
    response = client.post(
        "/quotes",
        json=valid_payload(),
        headers={**auth_headers(), "X-Correlation-Id": "corr-abc-123456"},
    )
    assert response.status_code == 201
    assert response.headers["X-Correlation-Id"] == "corr-abc-123456"


def test_missing_token_is_401(client):
    response = client.post("/quotes", json=valid_payload())
    assert response.status_code == 401
    assert response.headers["content-type"].startswith("application/problem+json")
    assert "Bearer" in response.headers["WWW-Authenticate"]
    assert response.json()["title"] == "Unauthorized"


def test_wrong_scope_is_403(client):
    response = client.post(
        "/quotes", json=valid_payload(), headers=auth_headers(scopes=("quotes:read",))
    )
    assert response.status_code == 403
    body = response.json()
    assert body["status"] == 403
    assert "quotes:write" in body["detail"]


def test_expired_token_is_401(client):
    expired = jwt.encode(
        {
            "iss": SETTINGS.issuer,
            "aud": SETTINGS.audience,
            "sub": "svc",
            "scope": "quotes:write",
            "iat": 1_700_000_000,
            "exp": 1_700_000_600,
        },
        SETTINGS.key,
        algorithm="HS256",
    )
    response = client.post(
        "/quotes", json=valid_payload(), headers={"Authorization": f"Bearer {expired}"}
    )
    assert response.status_code == 401


def test_long_lived_token_is_rejected(client):
    response = client.post(
        "/quotes",
        json=valid_payload(),
        headers=auth_headers(lifetime=timedelta(hours=2)),
    )
    assert response.status_code == 401
    assert "short lived" in response.json()["detail"]


def test_token_signed_with_wrong_key_is_401(client):
    forged = jwt.encode(
        {"iss": SETTINGS.issuer, "aud": SETTINGS.audience, "sub": "x", "iat": 0, "exp": 9_999_999_999},
        "another-signing-secret-00000000000",
        algorithm="HS256",
    )
    response = client.post(
        "/quotes", json=valid_payload(), headers={"Authorization": f"Bearer {forged}"}
    )
    assert response.status_code == 401


def test_invalid_payload_returns_machine_readable_400(client):
    payload = valid_payload()
    payload["vehicles"][0]["vin"] = "TOO-SHORT"
    payload["drivers"][0]["licence_state"] = "texas"
    response = client.post("/quotes", json=payload, headers=auth_headers())
    assert response.status_code == 400
    assert response.headers["content-type"].startswith("application/problem+json")
    body = response.json()
    assert body["type"].endswith("/validation-error")
    pointers = {error["pointer"] for error in body["errors"]}
    assert "/vehicles/0/vin" in pointers
    assert "/drivers/0/licence_state" in pointers
    assert all({"pointer", "code", "message"} <= set(error) for error in body["errors"])


def test_unknown_field_is_rejected(client):
    response = client.post(
        "/quotes", json=valid_payload(injection="'; DROP TABLE quotes;--"), headers=auth_headers()
    )
    assert response.status_code == 400
    assert any(error["pointer"] == "/injection" for error in response.json()["errors"])


def test_malformed_json_is_400(client):
    response = client.post(
        "/quotes",
        content=b"{not json",
        headers={**auth_headers(), "Content-Type": "application/json"},
    )
    assert response.status_code == 400
    assert response.json()["title"] == "Malformed JSON"


def test_unsupported_media_type_is_415(client):
    response = client.post(
        "/quotes",
        content=b"product=auto",
        headers={**auth_headers(), "Content-Type": "application/x-www-form-urlencoded"},
    )
    assert response.status_code == 415


def test_underage_driver_is_rejected(client):
    payload = valid_payload()
    payload["drivers"][0]["birth_date"] = "2020-01-01"
    response = client.post("/quotes", json=payload, headers=auth_headers())
    assert response.status_code == 400
    assert any("16 years old" in error["message"] for error in response.json()["errors"])


def test_idempotency_key_prevents_duplicate_processing(client):
    headers = {**auth_headers(), "Idempotency-Key": "11111111-2222-3333-4444-555555555555"}
    first = client.post("/quotes", json=valid_payload(), headers=headers)
    second = client.post("/quotes", json=valid_payload(), headers=headers)
    assert first.status_code == 201
    assert second.status_code == 201
    assert second.headers["Idempotent-Replay"] == "true"
    assert first.json()["quote_id"] == second.json()["quote_id"]
    assert first.json() == second.json()


def test_idempotency_key_reuse_with_different_body_is_409(client):
    headers = {**auth_headers(), "Idempotency-Key": "11111111-2222-3333-4444-555555555555"}
    assert client.post("/quotes", json=valid_payload(), headers=headers).status_code == 201
    changed = valid_payload()
    changed["coverage"]["level"] = "premium"
    conflict = client.post("/quotes", json=changed, headers=headers)
    assert conflict.status_code == 409
    assert conflict.json()["type"].endswith("/idempotency-key-conflict")


def test_idempotency_key_is_scoped_to_principal(client):
    key = "11111111-2222-3333-4444-555555555555"
    first = client.post(
        "/quotes", json=valid_payload(), headers={**auth_headers(), "Idempotency-Key": key}
    )
    other = mint_access_token(subject="svc-other", scopes=["quotes:write"], settings=SETTINGS)
    second = client.post(
        "/quotes",
        json=valid_payload(),
        headers={"Authorization": f"Bearer {other}", "Idempotency-Key": key},
    )
    assert first.status_code == second.status_code == 201
    assert first.json()["quote_id"] != second.json()["quote_id"]


def test_malformed_idempotency_key_is_400(client):
    response = client.post(
        "/quotes", json=valid_payload(), headers={**auth_headers(), "Idempotency-Key": "short"}
    )
    assert response.status_code == 400
    assert response.json()["title"] == "Invalid Idempotency-Key"


def test_failed_request_does_not_burn_the_idempotency_key(client):
    headers = {**auth_headers(), "Idempotency-Key": "11111111-2222-3333-4444-555555555555"}
    bad = valid_payload()
    bad["garaging_postal_code"] = "ABCDE"
    assert client.post("/quotes", json=bad, headers=headers).status_code == 400
    assert client.post("/quotes", json=valid_payload(), headers=headers).status_code == 201


def test_problem_responses_never_leak_stack_traces(client):
    payload = valid_payload()
    payload["coverage"]["deductible"] = -5
    body = client.post("/quotes", json=payload, headers=auth_headers()).text
    assert "Traceback" not in body
    assert "quotes_api/" not in body


def test_logs_are_json_and_carry_no_pii(client, caplog):
    with caplog.at_level(logging.INFO, logger="quote-api"):
        response = client.post("/quotes", json=valid_payload(), headers=auth_headers())
    assert response.status_code == 201
    records = [record for record in caplog.records if record.name == "quote-api"]
    assert records
    from quotes_api.logging_config import JsonFormatter

    formatter = JsonFormatter()
    for record in records:
        document = json.loads(formatter.format(record))
        assert document["correlation_id"]
        serialised = json.dumps(document)
        assert "1HGCM82633A004352" not in serialised
        assert "drv-001" not in serialised
        assert "svc-quote-portal" not in serialised
        assert "Bearer" not in serialised


def test_openapi_document_is_3_0_and_secured(client):
    spec = client.get("/openapi.json").json()
    assert spec["openapi"].startswith("3.0")
    operation = spec["paths"]["/quotes"]["post"]
    assert operation["security"] == [{"oauth2": ["quotes:write"]}]
    flows = spec["components"]["securitySchemes"]["oauth2"]["flows"]["clientCredentials"]
    assert "quotes:write" in flows["scopes"]
    assert "Idempotency-Key" in [param["name"] for param in operation["parameters"]]
    for status in ("400", "401", "403", "409"):
        assert status in operation["responses"]


def test_committed_spec_is_a_valid_openapi_30_document():
    import yaml
    from openapi_spec_validator import validate

    with open("openapi/quotes-api.yaml") as handle:
        spec = yaml.safe_load(handle)
    validate(spec)
    assert spec["openapi"] == "3.0.3"


def test_committed_openapi_spec_is_current():
    import subprocess
    import sys

    result = subprocess.run(
        [sys.executable, "scripts/export_openapi.py", "--check"],
        capture_output=True,
        text=True,
        check=False,
    )
    assert result.returncode == 0, result.stderr
