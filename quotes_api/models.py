"""Request/response models for the quote API.

The JSON Schema used for request body validation is derived from these models
and is published as part of the OpenAPI 3.0 document.
"""

from __future__ import annotations

from datetime import date, datetime, timezone
from enum import Enum
from typing import Annotated, Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator

US_STATE = r"^[A-Z]{2}$"
ZIP_CODE = r"^\d{5}(-\d{4})?$"
VIN = r"^[A-HJ-NPR-Z0-9]{17}$"


class CoverageLevel(str, Enum):
    basic = "basic"
    standard = "standard"
    premium = "premium"


class UseType(str, Enum):
    commute = "commute"
    pleasure = "pleasure"
    business = "business"


class Vehicle(BaseModel):
    model_config = ConfigDict(extra="forbid")

    vin: Annotated[str, Field(pattern=VIN, description="17 character vehicle identification number")]
    year: Annotated[int, Field(ge=1900, le=2100)]
    make: Annotated[str, Field(min_length=1, max_length=40)]
    model: Annotated[str, Field(min_length=1, max_length=40)]
    annual_mileage: Annotated[int, Field(ge=0, le=200_000)]
    use_type: UseType


class Driver(BaseModel):
    model_config = ConfigDict(extra="forbid")

    driver_reference: Annotated[
        str,
        Field(
            min_length=1,
            max_length=64,
            pattern=r"^[A-Za-z0-9_-]+$",
            description="Pseudonymous driver reference. Never send names, SSNs or licence numbers.",
        ),
    ]
    birth_date: date
    licence_state: Annotated[str, Field(pattern=US_STATE)]
    licence_years: Annotated[int, Field(ge=0, le=80)]
    at_fault_accidents_5y: Annotated[int, Field(ge=0, le=20)]
    violations_5y: Annotated[int, Field(ge=0, le=20)]

    @field_validator("birth_date")
    @classmethod
    def _driver_of_age(cls, value: date) -> date:
        today = datetime.now(timezone.utc).date()
        age = today.year - value.year - ((today.month, today.day) < (value.month, value.day))
        if age < 16:
            raise ValueError("driver must be at least 16 years old")
        if age > 120:
            raise ValueError("birth_date is not plausible")
        return value


class Coverage(BaseModel):
    model_config = ConfigDict(extra="forbid")

    level: CoverageLevel
    deductible: Annotated[int, Field(ge=0, le=10_000)]
    liability_limit: Annotated[int, Field(ge=25_000, le=1_000_000)]


class QuoteRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    product: Literal["auto"]
    effective_date: date
    garaging_state: Annotated[str, Field(pattern=US_STATE)]
    garaging_postal_code: Annotated[str, Field(pattern=ZIP_CODE)]
    vehicles: Annotated[list[Vehicle], Field(min_length=1, max_length=5)]
    drivers: Annotated[list[Driver], Field(min_length=1, max_length=6)]
    coverage: Coverage


class RiskFactor(BaseModel):
    code: str
    weight: float


class QuoteResponse(BaseModel):
    quote_id: str
    status: Literal["rated"]
    premium_annual_cents: int
    currency: Literal["USD"]
    risk_score: float
    risk_factors: list[RiskFactor]
    expires_at: datetime
    correlation_id: str


class Problem(BaseModel):
    """RFC 7807 problem details."""

    type: str
    title: str
    status: int
    detail: str | None = None
    instance: str | None = None
    correlationId: str | None = None


class ValidationErrorItem(BaseModel):
    pointer: str = Field(description="JSON Pointer to the offending member of the request body")
    code: str
    message: str


class ValidationProblem(Problem):
    errors: list[ValidationErrorItem] = []
