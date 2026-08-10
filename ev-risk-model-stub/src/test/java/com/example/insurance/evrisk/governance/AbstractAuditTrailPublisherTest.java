package com.example.insurance.evrisk.governance;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

class AbstractAuditTrailPublisherTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void enrichesEventsWithActorCorrelationAndTimestamp() {
        List<AuditEvent> written = new ArrayList<>();
        AuditTrailPublisher publisher = publisher(written);
        MDC.put(AbstractAuditTrailPublisher.MDC_ACTOR, "client-vendor-x");
        MDC.put(AbstractAuditTrailPublisher.MDC_CORRELATION_ID, "corr-0001");
        try {
            publisher.publish(AuditEventType.SUBMISSION_RECEIVED, "model:vendor.test.model", "SUCCESS", Map.of("k", "v"));
        } finally {
            MDC.clear();
        }

        assertThat(written).hasSize(1);
        AuditEvent event = written.get(0);
        assertThat(event.actor()).isEqualTo("client-vendor-x");
        assertThat(event.correlationId()).isEqualTo("corr-0001");
        assertThat(event.occurredAt()).isEqualTo(NOW);
        assertThat(event.eventId()).isNotBlank();
        assertThat(event.attributes()).containsEntry("k", "v");
    }

    @Test
    void defaultsMissingContextToUnknown() {
        List<AuditEvent> written = new ArrayList<>();
        MDC.clear();
        publisher(written).publish(AuditEventType.ACCESS_DENIED, "model:none", "FAILURE", null);

        assertThat(written.get(0).actor()).isEqualTo("unknown");
        assertThat(written.get(0).correlationId()).isEqualTo("unknown");
        assertThat(written.get(0).attributes()).isEmpty();
    }

    private static AuditTrailPublisher publisher(List<AuditEvent> sink) {
        return new AbstractAuditTrailPublisher(Clock.fixed(NOW, ZoneOffset.UTC)) {

            @Override
            protected void write(AuditEvent event) {
                sink.add(event);
            }
        };
    }
}
