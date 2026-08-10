package com.example.insurance.evrisk.governance;

import java.time.Instant;
import java.util.Map;

/**
 * Immutable audit record. Attributes must contain only pseudonymized identifiers and metadata:
 * raw signal values, VINs and policyholder identifiers are never audited.
 *
 * @param eventId       unique identifier of the audit record
 * @param type          audit taxonomy entry
 * @param actor         authenticated client / subject identifier
 * @param correlationId request correlation identifier
 * @param resource      logical resource acted upon (for example {@code model:vendor-x})
 * @param outcome       {@code SUCCESS} or {@code FAILURE}
 * @param occurredAt    event time
 * @param attributes    non sensitive contextual attributes
 */
public record AuditEvent(
        String eventId,
        AuditEventType type,
        String actor,
        String correlationId,
        String resource,
        String outcome,
        Instant occurredAt,
        Map<String, String> attributes) {
}
