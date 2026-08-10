package com.example.insurance.evrisk.domain;

import java.time.Instant;
import java.util.List;

/**
 * Immutable result of combining submissions from several models for one vehicle.
 *
 * @param assessmentId  identifier of this assessment
 * @param vehicle       pseudonymized vehicle the assessment applies to
 * @param score         aggregated score
 * @param contributions per model explainability records
 * @param strategyId    identifier of the {@code RiskAggregationStrategy} that produced the score
 * @param aggregatedAt  time the aggregation ran
 */
public record AggregatedRiskAssessment(
        String assessmentId,
        VehicleReference vehicle,
        RiskScore score,
        List<ModelContribution> contributions,
        String strategyId,
        Instant aggregatedAt) {
}
