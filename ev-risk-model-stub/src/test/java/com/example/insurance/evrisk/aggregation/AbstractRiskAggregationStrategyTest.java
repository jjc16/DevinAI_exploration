package com.example.insurance.evrisk.aggregation;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Test stubs for the aggregation template. They are enabled together with the first concrete
 * strategy so the expected numerical behaviour is written against real actuarial rules rather than
 * placeholder ones.
 */
class AbstractRiskAggregationStrategyTest {

    @Test
    @Disabled("pending the first concrete RiskAggregationStrategy")
    void rejectsSubmissionSetBelowCredibilityQuorum() {
        // TODO: assert requireQuorum rejects fewer than ev-risk.aggregation.minimum-model-count models.
    }

    @Test
    @Disabled("pending the first concrete RiskAggregationStrategy")
    void weightsMustSumToOne() {
        // TODO: assert computeWeights returns weights summing to 1 for mixed external/internal sets.
    }

    @Test
    @Disabled("pending the first concrete RiskAggregationStrategy")
    void producesOneContributionPerModel() {
        // TODO: assert explain() emits an auditable contribution per submitted model.
    }
}
