package com.example.insurance.evrisk.model;

import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;

/**
 * Strategy contract for integrating a single risk model. One implementation per model (or per
 * model family) keeps transport, normalization and scoring concerns out of the API layer.
 *
 * <p>Implementations must be stateless and thread safe; they are resolved per request by
 * {@link RiskModelAdapterFactory}.</p>
 */
public interface RiskModelAdapter {

    /** Registration metadata this adapter serves. */
    RiskModelDescriptor descriptor();

    /**
     * Validates model specific invariants that cannot be expressed with bean validation
     * (signal cardinality, unit ranges, vendor specific required signals).
     *
     * @throws com.example.insurance.evrisk.error.RiskModelValidationException when invalid
     */
    void validate(RiskModelInput input);

    /** Maps a submission onto the carrier score scale. */
    RiskScore score(RiskModelInput input);
}
