package com.example.insurance.evrisk.aggregation;

import com.example.insurance.evrisk.domain.AggregatedRiskAssessment;
import com.example.insurance.evrisk.governance.AuditEventType;
import com.example.insurance.evrisk.governance.AuditTrailPublisher;
import com.example.insurance.evrisk.governance.PiiRedactor;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Service template: strategy selection, audit emission and failure classification are fixed;
 * subclasses provide submission retrieval and strategy resolution for their persistence and
 * configuration model.
 */
public abstract class AbstractRiskAggregationService implements RiskAggregationService {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    private final AuditTrailPublisher auditTrail;
    private final PiiRedactor redactor;

    protected AbstractRiskAggregationService(AuditTrailPublisher auditTrail, PiiRedactor redactor) {
        this.auditTrail = auditTrail;
        this.redactor = redactor;
    }

    @Override
    public final AggregatedRiskAssessment assess(String vinToken, String strategyId) {
        String maskedVin = redactor.maskToken(vinToken);
        auditTrail.publish(
                AuditEventType.AGGREGATION_REQUESTED,
                "vehicle:" + maskedVin,
                "SUCCESS",
                Map.of("requestedStrategy", strategyId == null ? "default" : strategyId));
        try {
            List<ScoredSubmission> submissions = loadSubmissions(vinToken);
            RiskAggregationStrategy strategy = selectStrategy(strategyId, submissions);
            AggregatedRiskAssessment assessment = strategy.aggregate(submissions.isEmpty()
                    ? null
                    : submissions.get(0).input().vehicle(), submissions);
            auditTrail.publish(
                    AuditEventType.AGGREGATION_COMPLETED,
                    "vehicle:" + maskedVin,
                    "SUCCESS",
                    Map.of(
                            "strategyId", strategy.strategyId(),
                            "modelCount", Integer.toString(submissions.size()),
                            "assessmentId", assessment.assessmentId()));
            return assessment;
        } catch (RuntimeException ex) {
            auditTrail.publish(
                    AuditEventType.AGGREGATION_COMPLETED,
                    "vehicle:" + maskedVin,
                    "FAILURE",
                    Map.of("reason", ex.getClass().getSimpleName()));
            throw ex;
        }
    }

    /** Loads the scored submissions eligible for aggregation (effective dating, retention window). */
    protected abstract List<ScoredSubmission> loadSubmissions(String vinToken);

    /** Resolves the strategy to apply; must fail closed when the requested strategy is unknown. */
    protected abstract RiskAggregationStrategy selectStrategy(String strategyId, List<ScoredSubmission> submissions);
}
