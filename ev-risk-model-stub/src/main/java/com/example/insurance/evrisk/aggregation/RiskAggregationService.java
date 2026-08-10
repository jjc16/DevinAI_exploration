package com.example.insurance.evrisk.aggregation;

import com.example.insurance.evrisk.domain.AggregatedRiskAssessment;

/** Entry point used by the API layer to obtain an aggregated assessment for a vehicle. */
public interface RiskAggregationService {

    /**
     * @param vinToken   pseudonymized vehicle identifier
     * @param strategyId requested strategy, {@code null} to use the configured default
     */
    AggregatedRiskAssessment assess(String vinToken, String strategyId);
}
