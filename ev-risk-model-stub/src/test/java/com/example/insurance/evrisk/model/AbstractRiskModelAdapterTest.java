package com.example.insurance.evrisk.model;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;
import com.example.insurance.evrisk.domain.RiskSignal;
import com.example.insurance.evrisk.domain.RiskSignalCategory;
import com.example.insurance.evrisk.domain.VehicleReference;
import com.example.insurance.evrisk.error.RiskModelValidationException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Verifies the invariant checks that the adapter template enforces for every integration. */
class AbstractRiskModelAdapterTest {

    @Test
    void rejectsSubmissionWithNoSignals() {
        RiskModelAdapter adapter = adapter(ModelOrigin.EXTERNAL, true);
        assertThatThrownBy(() -> adapter.validate(input(ModelOrigin.EXTERNAL, List.of())))
                .isInstanceOf(RiskModelValidationException.class)
                .hasMessageContaining("at least one risk signal");
    }

    @Test
    void rejectsOriginMismatch() {
        RiskModelAdapter adapter = adapter(ModelOrigin.EXTERNAL, true);
        assertThatThrownBy(() -> adapter.validate(input(ModelOrigin.INTERNAL, List.of(signal()))))
                .isInstanceOf(RiskModelValidationException.class)
                .hasMessageContaining("does not match registered origin");
    }

    @Test
    void rejectsDisabledModel() {
        RiskModelAdapter adapter = adapter(ModelOrigin.EXTERNAL, false);
        assertThatThrownBy(() -> adapter.validate(input(ModelOrigin.EXTERNAL, List.of(signal()))))
                .isInstanceOf(RiskModelValidationException.class)
                .hasMessageContaining("disabled");
    }

    @Test
    void acceptsWellFormedSubmission() {
        RiskModelAdapter adapter = adapter(ModelOrigin.EXTERNAL, true);
        assertThatCode(() -> adapter.validate(input(ModelOrigin.EXTERNAL, List.of(signal())))).doesNotThrowAnyException();
    }

    private static RiskModelAdapter adapter(ModelOrigin origin, boolean enabled) {
        return new AbstractExternalRiskModelAdapter() {

            @Override
            public RiskModelDescriptor descriptor() {
                return new RiskModelDescriptor(
                        "vendor.test.model", "1.0.0", origin, Set.of("ev-risk.submit.external"), 365, enabled);
            }

            @Override
            protected void verifyVendorAttestation(RiskModelInput input) {
                // test double: attestation verification is out of scope here
            }

            @Override
            protected void enforceFreshnessPolicy(RiskModelInput input) {
                // test double: freshness policy is out of scope here
            }

            @Override
            protected void validateVendorPayload(RiskModelInput input) {
                // test double: no vendor specific rules
            }

            @Override
            public RiskScore score(RiskModelInput input) {
                return new RiskScore(BigDecimal.ONE, "carrier.ev.v1", "A", null);
            }
        };
    }

    private static RiskModelInput input(ModelOrigin origin, List<RiskSignal> signals) {
        return new RiskModelInput(
                "submission-0001",
                "vendor.test.model",
                "1.0.0",
                origin,
                new VehicleReference("tok_9f2c41ab77de", null, "GenericEV", 2024, "LFP"),
                signals,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T00:00:01Z"),
                "corr-0001");
    }

    private static RiskSignal signal() {
        return new RiskSignal(
                "battery.state_of_health",
                RiskSignalCategory.BATTERY_HEALTH,
                new BigDecimal("0.92"),
                "ratio",
                new BigDecimal("0.9"),
                Instant.parse("2026-01-01T00:00:00Z"));
    }
}
