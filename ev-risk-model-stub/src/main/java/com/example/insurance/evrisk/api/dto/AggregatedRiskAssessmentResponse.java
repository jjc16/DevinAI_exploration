package com.example.insurance.evrisk.api.dto;

import com.example.insurance.evrisk.domain.AggregatedRiskAssessment;
import com.example.insurance.evrisk.domain.ModelContribution;
import com.example.insurance.evrisk.domain.ModelOrigin;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Schema(description = "Aggregated EV risk assessment with per model explainability")
public record AggregatedRiskAssessmentResponse(
        String assessmentId,
        String vinToken,
        BigDecimal score,
        String scaleId,
        String band,
        String strategyId,
        Instant aggregatedAt,
        List<ContributionView> contributions) {

    @Schema(description = "How one model influenced the aggregated score")
    public record ContributionView(
            String modelId, String modelVersion, ModelOrigin origin, BigDecimal weight, String rationale) {
    }

    public static AggregatedRiskAssessmentResponse from(AggregatedRiskAssessment assessment) {
        List<ContributionView> views = assessment.contributions().stream()
                .map(AggregatedRiskAssessmentResponse::toView)
                .toList();
        return new AggregatedRiskAssessmentResponse(
                assessment.assessmentId(),
                assessment.vehicle() == null ? null : assessment.vehicle().vinToken(),
                assessment.score().value(),
                assessment.score().scaleId(),
                assessment.score().band(),
                assessment.strategyId(),
                assessment.aggregatedAt(),
                views);
    }

    private static ContributionView toView(ModelContribution contribution) {
        return new ContributionView(
                contribution.modelId(),
                contribution.modelVersion(),
                contribution.origin(),
                contribution.weight(),
                contribution.rationale());
    }
}
