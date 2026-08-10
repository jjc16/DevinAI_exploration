package com.example.insurance.evrisk.ingestion;

import com.example.insurance.evrisk.aggregation.ScoredSubmission;
import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;
import com.example.insurance.evrisk.error.NotImplementedFeatureException;
import java.util.List;

/**
 * Non persistent placeholder store. Reads fail with HTTP 501 and writes are dropped, which makes
 * the missing persistence tier obvious during integration.
 *
 * <p>TODO: replace with the encrypted, retention aware submission repository.</p>
 */
public class StubRiskSubmissionStore implements RiskSubmissionStore {

    @Override
    public boolean exists(String submissionId) {
        return false;
    }

    @Override
    public void save(RiskModelInput redactedInput, RiskScore score) {
        // no-op placeholder
    }

    @Override
    public List<ScoredSubmission> findByVinToken(String vinToken) {
        throw new NotImplementedFeatureException("submission store queries");
    }
}
