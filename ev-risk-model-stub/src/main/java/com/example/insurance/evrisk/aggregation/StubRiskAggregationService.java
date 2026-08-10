package com.example.insurance.evrisk.aggregation;

import com.example.insurance.evrisk.error.NotImplementedFeatureException;
import com.example.insurance.evrisk.governance.AuditTrailPublisher;
import com.example.insurance.evrisk.governance.PiiRedactor;
import java.util.List;

/**
 * Placeholder wiring so the service starts and the API contract is exercisable end to end. Every
 * hook fails with HTTP 501 rather than inventing an actuarially meaningless score.
 *
 * <p>TODO: replace with an implementation backed by the submission store and the filed rating
 * plan's strategy registry.</p>
 */
public class StubRiskAggregationService extends AbstractRiskAggregationService {

    public StubRiskAggregationService(AuditTrailPublisher auditTrail, PiiRedactor redactor) {
        super(auditTrail, redactor);
    }

    @Override
    protected List<ScoredSubmission> loadSubmissions(String vinToken) {
        throw new NotImplementedFeatureException("submission retrieval for aggregation");
    }

    @Override
    protected RiskAggregationStrategy selectStrategy(String strategyId, List<ScoredSubmission> submissions) {
        throw new NotImplementedFeatureException("aggregation strategy selection");
    }
}
