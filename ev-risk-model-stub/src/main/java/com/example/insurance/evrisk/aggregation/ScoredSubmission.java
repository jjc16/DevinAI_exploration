package com.example.insurance.evrisk.aggregation;

import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;

/** A stored submission together with the score its adapter produced. */
public record ScoredSubmission(RiskModelInput input, RiskScore score) {
}
