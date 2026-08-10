package com.example.insurance.evrisk.aggregation;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.insurance.evrisk.error.NotImplementedFeatureException;
import com.example.insurance.evrisk.governance.AbstractAuditTrailPublisher;
import com.example.insurance.evrisk.governance.AuditEvent;
import com.example.insurance.evrisk.governance.AuditEventType;
import com.example.insurance.evrisk.governance.AuditTrailPublisher;
import com.example.insurance.evrisk.governance.MinimizingPiiRedactor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StubRiskAggregationServiceTest {

    @Test
    void auditsRequestAndFailureWhileSurfacingNotImplemented() {
        List<AuditEvent> audited = new ArrayList<>();
        AuditTrailPublisher publisher =
                new AbstractAuditTrailPublisher(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC)) {

                    @Override
                    protected void write(AuditEvent event) {
                        audited.add(event);
                    }
                };
        RiskAggregationService service = new StubRiskAggregationService(publisher, new MinimizingPiiRedactor());

        assertThatThrownBy(() -> service.assess("tok_9f2c41ab77de", null))
                .isInstanceOf(NotImplementedFeatureException.class);

        assertThat(audited).extracting(AuditEvent::type)
                .containsExactly(AuditEventType.AGGREGATION_REQUESTED, AuditEventType.AGGREGATION_COMPLETED);
        assertThat(audited.get(1).outcome()).isEqualTo("FAILURE");
        assertThat(audited.get(0).resource()).isEqualTo("vehicle:***77de");
    }
}
