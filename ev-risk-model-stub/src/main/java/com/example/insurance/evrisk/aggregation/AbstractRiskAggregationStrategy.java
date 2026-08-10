package com.example.insurance.evrisk.aggregation;

import com.example.insurance.evrisk.domain.AggregatedRiskAssessment;
import com.example.insurance.evrisk.domain.ModelContribution;
import com.example.insurance.evrisk.domain.RiskScore;
import com.example.insurance.evrisk.domain.VehicleReference;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Aggregation template. The orchestration (quorum check, weighting, combination, banding,
 * explainability assembly) is fixed here so that every strategy produces an auditable, explainable
 * assessment; subclasses supply only the actuarial mathematics.
 */
public abstract class AbstractRiskAggregationStrategy implements RiskAggregationStrategy {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    private final Clock clock;

    protected AbstractRiskAggregationStrategy(Clock clock) {
        this.clock = clock;
    }

    @Override
    public final AggregatedRiskAssessment aggregate(VehicleReference vehicle, List<ScoredSubmission> submissions) {
        if (!supports(submissions)) {
            throw new IllegalArgumentException(
                    "strategy %s does not support the supplied submission set".formatted(strategyId()));
        }
        requireQuorum(submissions);
        Map<String, BigDecimal> weights = computeWeights(submissions);
        RiskScore aggregated = combine(submissions, weights);
        List<ModelContribution> contributions = explain(submissions, weights, aggregated);
        return new AggregatedRiskAssessment(
                UUID.randomUUID().toString(), vehicle, aggregated, contributions, strategyId(), clock.instant());
    }

    /**
     * Enforces the minimum credible set of models before an assessment may be produced.
     *
     * <p>TODO: implement using the filed rating plan's credibility rules.</p>
     */
    protected abstract void requireQuorum(List<ScoredSubmission> submissions);

    /** Returns the weight per {@code modelId}; weights must sum to one. */
    protected abstract Map<String, BigDecimal> computeWeights(List<ScoredSubmission> submissions);

    /** Combines the weighted model scores onto the carrier score scale. */
    protected abstract RiskScore combine(List<ScoredSubmission> submissions, Map<String, BigDecimal> weights);

    /** Builds the per model explainability records retained for rate justification. */
    protected abstract List<ModelContribution> explain(
            List<ScoredSubmission> submissions, Map<String, BigDecimal> weights, RiskScore aggregated);
}
