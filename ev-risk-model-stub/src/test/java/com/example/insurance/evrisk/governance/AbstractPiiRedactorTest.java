package com.example.insurance.evrisk.governance;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.VehicleReference;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AbstractPiiRedactorTest {

    private final PiiRedactor redactor = new MinimizingPiiRedactor();

    @Test
    void masksAllButTheTokenSuffix() {
        assertThat(redactor.maskToken("tok_9f2c41ab77de")).isEqualTo("***77de");
        assertThat(redactor.maskToken("abc")).isEqualTo("***");
        assertThat(redactor.maskToken(null)).isEqualTo("***");
    }

    @Test
    void dropsPolicyTokenBeforeStorage() {
        RiskModelInput input = new RiskModelInput(
                "submission-0001",
                "vendor.test.model",
                "1.0.0",
                ModelOrigin.EXTERNAL,
                new VehicleReference("tok_9f2c41ab77de", "tok_polc84f1de23a", "GenericEV", 2024, "LFP"),
                List.of(),
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T00:00:01Z"),
                "corr-0001");

        RiskModelInput redacted = redactor.redactForStorage(input);

        assertThat(redacted.vehicle().policyToken()).isNull();
        assertThat(redacted.vehicle().vinToken()).isEqualTo("tok_9f2c41ab77de");
    }
}
