package com.example.insurance.evrisk.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Externalized controls for the stub. Defaults are deliberately conservative: limits must be raised
 * explicitly per environment rather than discovered in production.
 */
@Validated
@ConfigurationProperties(prefix = "ev-risk")
public record EvRiskProperties(Api api, RateLimit rateLimit, Aggregation aggregation, Retention retention) {

    public EvRiskProperties {
        api = api == null ? new Api(true) : api;
        rateLimit = rateLimit == null ? new RateLimit(true, 120, 20) : rateLimit;
        aggregation = aggregation == null ? new Aggregation("carrier.ev.default", 2) : aggregation;
        retention = retention == null ? new Retention(1095) : retention;
    }

    /** @param docsEnabled expose OpenAPI/Swagger UI; disable in production per hardening policy */
    public record Api(boolean docsEnabled) {
    }

    /**
     * @param enabled            enable the in process rate limiter
     * @param requestsPerMinute  sustained per client budget
     * @param burstCapacity      additional burst allowance
     */
    public record RateLimit(boolean enabled, @Min(1) int requestsPerMinute, @Min(1) int burstCapacity) {
    }

    /**
     * @param defaultStrategyId  strategy used when the caller does not request one
     * @param minimumModelCount  credibility floor before an assessment may be returned
     */
    public record Aggregation(@NotBlank String defaultStrategyId, @Min(1) int minimumModelCount) {
    }

    /** @param rawSubmissionDays retention window for raw submissions (data governance) */
    public record Retention(@Min(1) int rawSubmissionDays) {
    }
}
