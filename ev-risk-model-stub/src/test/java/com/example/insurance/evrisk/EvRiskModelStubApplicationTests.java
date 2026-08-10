package com.example.insurance.evrisk;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.insurance.evrisk.aggregation.RiskAggregationService;
import com.example.insurance.evrisk.governance.AuditTrailPublisher;
import com.example.insurance.evrisk.ingestion.RiskModelIngestionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class EvRiskModelStubApplicationTests {

    @Autowired
    private RiskModelIngestionService ingestionService;

    @Autowired
    private RiskAggregationService aggregationService;

    @Autowired
    private AuditTrailPublisher auditTrailPublisher;

    @Test
    void contextLoadsWithStubExtensionPoints() {
        assertThat(ingestionService).isNotNull();
        assertThat(aggregationService).isNotNull();
        assertThat(auditTrailPublisher).isNotNull();
    }
}
