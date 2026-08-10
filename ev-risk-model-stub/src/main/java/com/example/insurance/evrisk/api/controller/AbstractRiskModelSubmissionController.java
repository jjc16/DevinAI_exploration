package com.example.insurance.evrisk.api.controller;

import com.example.insurance.evrisk.api.dto.RiskModelSubmissionRequest;
import com.example.insurance.evrisk.api.dto.SubmissionReceiptResponse;
import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.domain.SubmissionReceipt;
import com.example.insurance.evrisk.governance.AbstractAuditTrailPublisher;
import com.example.insurance.evrisk.ingestion.RiskModelIngestionService;
import java.time.Clock;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Shared submission handling for the external and internal endpoints. Subclasses only declare their
 * route, origin and required scope, which keeps the two surfaces behaviourally identical while
 * letting them be authorized, rate limited and audited independently.
 */
public abstract class AbstractRiskModelSubmissionController {

    private final RiskModelIngestionService ingestionService;
    private final Clock clock;

    protected AbstractRiskModelSubmissionController(RiskModelIngestionService ingestionService, Clock clock) {
        this.ingestionService = ingestionService;
        this.clock = clock;
    }

    /** Provenance stamped onto every submission received by this controller. */
    protected abstract ModelOrigin origin();

    protected final ResponseEntity<SubmissionReceiptResponse> handleSubmission(RiskModelSubmissionRequest request) {
        String correlationId = MDC.get(AbstractAuditTrailPublisher.MDC_CORRELATION_ID);
        SubmissionReceipt receipt =
                ingestionService.ingest(request.toDomain(origin(), clock.instant(), correlationId));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(SubmissionReceiptResponse.from(receipt));
    }
}
