package com.example.insurance.evrisk.config;

import com.example.insurance.evrisk.aggregation.RiskAggregationService;
import com.example.insurance.evrisk.aggregation.StubRiskAggregationService;
import com.example.insurance.evrisk.governance.AuditTrailPublisher;
import com.example.insurance.evrisk.governance.MinimizingPiiRedactor;
import com.example.insurance.evrisk.governance.PiiRedactor;
import com.example.insurance.evrisk.governance.StructuredLogAuditTrailPublisher;
import com.example.insurance.evrisk.ingestion.RiskModelIngestionService;
import com.example.insurance.evrisk.ingestion.RiskSubmissionStore;
import com.example.insurance.evrisk.ingestion.StubRiskModelIngestionService;
import com.example.insurance.evrisk.ingestion.StubRiskSubmissionStore;
import com.example.insurance.evrisk.model.registry.RiskModelAdapterFactory;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Supplies placeholder beans for every extension point so the application boots and its contract is
 * testable before any concrete model integration exists. Each bean is
 * {@link ConditionalOnMissingBean}: providing a real implementation in an integrating module
 * silently replaces the stub.
 */
@Configuration
public class StubDefaultsConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    public PiiRedactor piiRedactor() {
        return new MinimizingPiiRedactor();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuditTrailPublisher auditTrailPublisher(Clock clock) {
        return new StructuredLogAuditTrailPublisher(clock);
    }

    @Bean
    @ConditionalOnMissingBean
    public RiskSubmissionStore riskSubmissionStore() {
        return new StubRiskSubmissionStore();
    }

    @Bean
    @ConditionalOnMissingBean
    public RiskModelIngestionService riskModelIngestionService(
            RiskModelAdapterFactory adapterFactory,
            AuditTrailPublisher auditTrail,
            PiiRedactor redactor,
            Clock clock,
            RiskSubmissionStore store) {
        return new StubRiskModelIngestionService(adapterFactory, auditTrail, redactor, clock, store);
    }

    @Bean
    @ConditionalOnMissingBean
    public RiskAggregationService riskAggregationService(AuditTrailPublisher auditTrail, PiiRedactor redactor) {
        return new StubRiskAggregationService(auditTrail, redactor);
    }
}
