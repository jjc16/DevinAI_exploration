package com.example.insurance.evrisk.ingestion;

import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;
import com.example.insurance.evrisk.governance.AuditTrailPublisher;
import com.example.insurance.evrisk.governance.PiiRedactor;
import com.example.insurance.evrisk.model.registry.RiskModelAdapterFactory;
import java.time.Clock;

/**
 * Default wiring that keeps the API contract exercisable while concrete persistence and eventing
 * are pending.
 *
 * <p>TODO: persist through the encrypted submission store and publish to the risk event topic.</p>
 */
public class StubRiskModelIngestionService extends AbstractRiskModelIngestionService {

    private final RiskSubmissionStore store;

    public StubRiskModelIngestionService(
            RiskModelAdapterFactory adapterFactory,
            AuditTrailPublisher auditTrail,
            PiiRedactor redactor,
            Clock clock,
            RiskSubmissionStore store) {
        super(adapterFactory, auditTrail, redactor, clock);
        this.store = store;
    }

    @Override
    protected boolean isDuplicate(String submissionId) {
        return store.exists(submissionId);
    }

    @Override
    protected void persist(RiskModelInput redactedInput, RiskScore score) {
        store.save(redactedInput, score);
    }

    @Override
    protected void publishAccepted(RiskModelInput input, RiskScore score) {
        log.debug("submission {} accepted for model {}", input.submissionId(), input.modelId());
    }
}
