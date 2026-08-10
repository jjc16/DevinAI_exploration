package com.example.insurance.evrisk.support;

import com.example.insurance.evrisk.api.dto.RiskModelSubmissionRequest;
import com.example.insurance.evrisk.api.dto.RiskSignalDto;
import com.example.insurance.evrisk.api.dto.VehicleReferenceDto;
import com.example.insurance.evrisk.domain.RiskSignalCategory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Request builders shared by the API tests. */
public final class TestSubmissions {

    public static final String VIN_TOKEN = "tok_9f2c41ab77de";

    private TestSubmissions() {
    }

    public static RiskModelSubmissionRequest valid(String modelId) {
        return new RiskModelSubmissionRequest(
                "b2f5a5b6-1f1d-4f1e-8a55-0f1f2a3b4c5d",
                modelId,
                "2.4.1",
                new VehicleReferenceDto(VIN_TOKEN, null, "GenericEV Model S", 2024, "LFP"),
                List.of(new RiskSignalDto(
                        "battery.state_of_health",
                        RiskSignalCategory.BATTERY_HEALTH,
                        new BigDecimal("0.92"),
                        "ratio",
                        new BigDecimal("0.87"),
                        Instant.parse("2026-01-01T00:00:00Z"))),
                Instant.parse("2026-01-01T00:00:00Z"));
    }

    /** Raw VIN instead of a token: must be rejected by request validation, not by a downstream layer. */
    public static RiskModelSubmissionRequest withRawVin(String modelId) {
        RiskModelSubmissionRequest base = valid(modelId);
        return new RiskModelSubmissionRequest(
                base.submissionId(),
                base.modelId(),
                base.modelVersion(),
                new VehicleReferenceDto("1HGCM82633A004352", null, "GenericEV Model S", 2024, "LFP"),
                base.signals(),
                base.effectiveAt());
    }
}
