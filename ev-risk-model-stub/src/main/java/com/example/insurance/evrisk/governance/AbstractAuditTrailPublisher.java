package com.example.insurance.evrisk.governance;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;

/**
 * Template publisher. Enrichment (actor, correlation id, timestamps, id generation) is final so
 * that every audit sink produces records with the same, complete shape; subclasses only choose
 * where the record is written (WORM store, Kafka topic, SIEM).
 */
public abstract class AbstractAuditTrailPublisher implements AuditTrailPublisher {

    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_ACTOR = "actor";

    private final Clock clock;

    protected AbstractAuditTrailPublisher(Clock clock) {
        this.clock = clock;
    }

    @Override
    public final void publish(AuditEventType type, String resource, String outcome, Map<String, String> attributes) {
        AuditEvent event = new AuditEvent(
                UUID.randomUUID().toString(),
                type,
                orUnknown(MDC.get(MDC_ACTOR)),
                orUnknown(MDC.get(MDC_CORRELATION_ID)),
                resource,
                outcome,
                clock.instant(),
                attributes == null ? Map.of() : Map.copyOf(attributes));
        write(event);
    }

    /** Persists the enriched record. Implementations must be non blocking or bounded. */
    protected abstract void write(AuditEvent event);

    private static String orUnknown(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
