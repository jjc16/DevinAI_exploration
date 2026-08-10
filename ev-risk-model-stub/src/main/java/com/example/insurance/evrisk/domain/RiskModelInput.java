package com.example.insurance.evrisk.domain;

import java.time.Instant;
import java.util.List;

/**
 * Canonical, origin agnostic representation of one risk model submission. Adapters translate
 * transport specific payloads into this type so that aggregation never depends on a vendor
 * wire format.
 *
 * @param submissionId  idempotency key supplied by the caller
 * @param modelId       registered model identifier
 * @param modelVersion  semantic version of the model that produced the signals
 * @param origin        external or internal provenance
 * @param vehicle       pseudonymized vehicle reference
 * @param signals       normalized signals produced by the model
 * @param effectiveAt   business time the submission applies to
 * @param receivedAt    system time the submission entered this service
 * @param correlationId request correlation identifier propagated to audit records
 */
public record RiskModelInput(
        String submissionId,
        String modelId,
        String modelVersion,
        ModelOrigin origin,
        VehicleReference vehicle,
        List<RiskSignal> signals,
        Instant effectiveAt,
        Instant receivedAt,
        String correlationId) {
}
