"""Deterministic real-time risk scoring and premium rating.

The weights below are a placeholder for the actuarial model; the contract of
this module is what the API depends on: a bounded risk score and the factors
that produced it.
"""

from __future__ import annotations

from datetime import date, datetime, timedelta, timezone

from .models import CoverageLevel, QuoteRequest, QuoteResponse, RiskFactor, UseType

BASE_PREMIUM_CENTS = 90_000
QUOTE_VALIDITY = timedelta(days=30)

_COVERAGE_MULTIPLIER = {
    CoverageLevel.basic: 0.85,
    CoverageLevel.standard: 1.0,
    CoverageLevel.premium: 1.35,
}

_USE_TYPE_WEIGHT = {
    UseType.pleasure: 0.0,
    UseType.commute: 0.15,
    UseType.business: 0.3,
}


def _age(birth_date: date, today: date) -> int:
    return today.year - birth_date.year - ((today.month, today.day) < (birth_date.month, birth_date.day))


def score(request: QuoteRequest, *, today: date | None = None) -> tuple[float, list[RiskFactor]]:
    today = today or datetime.now(timezone.utc).date()
    factors: list[RiskFactor] = []

    youngest = min(_age(driver.birth_date, today) for driver in request.drivers)
    if youngest < 25:
        factors.append(RiskFactor(code="YOUNG_DRIVER", weight=round((25 - youngest) * 0.06, 4)))

    least_experienced = min(driver.licence_years for driver in request.drivers)
    if least_experienced < 3:
        factors.append(RiskFactor(code="LOW_EXPERIENCE", weight=round((3 - least_experienced) * 0.05, 4)))

    accidents = sum(driver.at_fault_accidents_5y for driver in request.drivers)
    if accidents:
        factors.append(RiskFactor(code="AT_FAULT_ACCIDENTS", weight=round(accidents * 0.12, 4)))

    violations = sum(driver.violations_5y for driver in request.drivers)
    if violations:
        factors.append(RiskFactor(code="MOVING_VIOLATIONS", weight=round(violations * 0.07, 4)))

    mileage = max(vehicle.annual_mileage for vehicle in request.vehicles)
    if mileage > 12_000:
        factors.append(RiskFactor(code="HIGH_MILEAGE", weight=round((mileage - 12_000) / 100_000, 4)))

    use_weight = max(_USE_TYPE_WEIGHT[vehicle.use_type] for vehicle in request.vehicles)
    if use_weight:
        factors.append(RiskFactor(code="VEHICLE_USE", weight=use_weight))

    if len(request.vehicles) > 1:
        factors.append(RiskFactor(code="MULTI_VEHICLE", weight=-0.05 * (len(request.vehicles) - 1)))

    raw = 1.0 + sum(factor.weight for factor in factors)
    return round(min(max(raw, 0.3), 5.0), 4), factors


def rate(request: QuoteRequest, quote_id: str, correlation_id: str) -> QuoteResponse:
    risk_score, factors = score(request)
    deductible_relief = 1.0 - min(request.coverage.deductible, 5_000) / 25_000
    limit_load = 1.0 + (request.coverage.liability_limit - 25_000) / 1_000_000

    premium = (
        BASE_PREMIUM_CENTS
        * risk_score
        * _COVERAGE_MULTIPLIER[request.coverage.level]
        * deductible_relief
        * limit_load
        * len(request.vehicles)
    )

    return QuoteResponse(
        quote_id=quote_id,
        status="rated",
        premium_annual_cents=round(premium),
        currency="USD",
        risk_score=risk_score,
        risk_factors=factors,
        expires_at=datetime.now(timezone.utc) + QUOTE_VALIDITY,
        correlation_id=correlation_id,
    )
