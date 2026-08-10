package com.example.insurance.evrisk.ingestion;

import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.SubmissionReceipt;

/** Entry point used by the API layer to ingest one risk model submission. */
public interface RiskModelIngestionService {

    SubmissionReceipt ingest(RiskModelInput input);
}
