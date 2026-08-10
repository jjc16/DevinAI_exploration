package com.example.insurance.evrisk.domain;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A single normalized measurement contributed by a risk model.
 *
 * @param name        stable signal identifier (for example {@code battery.state_of_health})
 * @param category    taxonomy bucket used by aggregation strategies
 * @param value       normalized numeric value; unit semantics are owned by the signal definition
 * @param unit        unit of measure, {@code null} when the value is dimensionless
 * @param confidence  model reported confidence in {@code [0,1]}, {@code null} when not supplied
 * @param observedAt  time the underlying observation was made, not the time it was received
 */
public record RiskSignal(
        String name,
        RiskSignalCategory category,
        BigDecimal value,
        String unit,
        BigDecimal confidence,
        Instant observedAt) {
}
