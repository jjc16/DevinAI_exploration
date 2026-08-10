package com.example.insurance.evrisk.domain;

import java.math.BigDecimal;

/**
 * Explainability record describing how one model influenced an aggregated assessment.
 * Retained so that adverse action / rate justification requirements can be met.
 */
public record ModelContribution(
        String modelId,
        String modelVersion,
        ModelOrigin origin,
        BigDecimal weight,
        RiskScore score,
        String rationale) {
}
