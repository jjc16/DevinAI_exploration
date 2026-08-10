package com.example.insurance.evrisk.aggregation;

import com.example.insurance.evrisk.domain.AggregatedRiskAssessment;
import com.example.insurance.evrisk.domain.VehicleReference;
import java.util.List;

/**
 * Strategy contract for combining several model scores into one assessment. Multiple strategies
 * coexist (credibility weighting, champion/challenger, regulatory filed model) and are selected
 * per request by {@link RiskAggregationService}.
 */
public interface RiskAggregationStrategy {

    String strategyId();

    /** Whether this strategy can score the supplied submission set. */
    boolean supports(List<ScoredSubmission> submissions);

    AggregatedRiskAssessment aggregate(VehicleReference vehicle, List<ScoredSubmission> submissions);
}
