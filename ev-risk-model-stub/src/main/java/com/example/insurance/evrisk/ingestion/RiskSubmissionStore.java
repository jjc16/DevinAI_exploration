package com.example.insurance.evrisk.ingestion;

import com.example.insurance.evrisk.aggregation.ScoredSubmission;
import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;
import java.util.List;

/**
 * Persistence boundary for submissions. Implementations own encryption at rest, retention and
 * legal hold behaviour.
 */
public interface RiskSubmissionStore {

    /** @return {@code true} when the submission id was already stored (idempotent replay) */
    boolean exists(String submissionId);

    void save(RiskModelInput redactedInput, RiskScore score);

    List<ScoredSubmission> findByVinToken(String vinToken);
}
