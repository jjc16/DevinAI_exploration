package com.example.insurance.evrisk.ingestion;

import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;
import com.example.insurance.evrisk.domain.SubmissionReceipt;
import com.example.insurance.evrisk.domain.SubmissionStatus;
import com.example.insurance.evrisk.governance.AuditEventType;
import com.example.insurance.evrisk.governance.AuditTrailPublisher;
import com.example.insurance.evrisk.governance.PiiRedactor;
import com.example.insurance.evrisk.model.RiskModelAdapter;
import com.example.insurance.evrisk.model.registry.RiskModelAdapterFactory;
import java.time.Clock;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ingestion template. The invariant pipeline - resolve adapter, validate, deduplicate, redact,
 * persist, audit, publish - is final so no integration can bypass a control. Subclasses implement
 * only persistence and downstream propagation.
 */
public abstract class AbstractRiskModelIngestionService implements RiskModelIngestionService {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    private final RiskModelAdapterFactory adapterFactory;
    private final AuditTrailPublisher auditTrail;
    private final PiiRedactor redactor;
    private final Clock clock;

    protected AbstractRiskModelIngestionService(
            RiskModelAdapterFactory adapterFactory,
            AuditTrailPublisher auditTrail,
            PiiRedactor redactor,
            Clock clock) {
        this.adapterFactory = adapterFactory;
        this.auditTrail = auditTrail;
        this.redactor = redactor;
        this.clock = clock;
    }

    @Override
    public final SubmissionReceipt ingest(RiskModelInput input) {
        String resource = "model:" + input.modelId();
        auditTrail.publish(
                AuditEventType.SUBMISSION_RECEIVED,
                resource,
                "SUCCESS",
                Map.of(
                        "submissionId", input.submissionId(),
                        "origin", input.origin().name(),
                        "vehicle", redactor.maskToken(input.vehicle().vinToken()),
                        "signalCount", Integer.toString(input.signals() == null ? 0 : input.signals().size())));
        try {
            RiskModelAdapter adapter = adapterFactory.require(input.modelId(), input.origin());
            adapter.validate(input);
            if (isDuplicate(input.submissionId())) {
                return new SubmissionReceipt(
                        input.submissionId(), SubmissionStatus.ACCEPTED, clock.instant(), true);
            }
            RiskScore score = adapter.score(input);
            persist(redactor.redactForStorage(input), score);
            publishAccepted(input, score);
            auditTrail.publish(
                    AuditEventType.SUBMISSION_ACCEPTED,
                    resource,
                    "SUCCESS",
                    Map.of("submissionId", input.submissionId(), "scoreScale", score.scaleId()));
            return new SubmissionReceipt(input.submissionId(), SubmissionStatus.ACCEPTED, clock.instant(), false);
        } catch (RuntimeException ex) {
            auditTrail.publish(
                    AuditEventType.SUBMISSION_REJECTED,
                    resource,
                    "FAILURE",
                    Map.of(
                            "submissionId", input.submissionId(),
                            "reason", ex.getClass().getSimpleName()));
            throw ex;
        }
    }

    /** Idempotency check against the submission store. */
    protected abstract boolean isDuplicate(String submissionId);

    /** Persists the redacted submission and its score. */
    protected abstract void persist(RiskModelInput redactedInput, RiskScore score);

    /**
     * Notifies downstream consumers (aggregation, underwriting workflow) that a submission was
     * accepted.
     */
    protected abstract void publishAccepted(RiskModelInput input, RiskScore score);
}
