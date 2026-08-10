package com.example.insurance.evrisk.domain;

import java.math.BigDecimal;

/**
 * Scored output of a model or of the aggregation layer.
 *
 * @param value      score value on the declared scale
 * @param scaleId    identifier of the score scale (for example {@code carrier.ev.v1})
 * @param band       discrete rating band derived from the value
 * @param confidence confidence in {@code [0,1]}, {@code null} when not supplied
 */
public record RiskScore(BigDecimal value, String scaleId, String band, BigDecimal confidence) {
}
