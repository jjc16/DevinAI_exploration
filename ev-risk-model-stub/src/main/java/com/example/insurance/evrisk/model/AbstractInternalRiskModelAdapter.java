package com.example.insurance.evrisk.model;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.error.RiskModelValidationException;

/**
 * Base class for carrier owned models. Internal submissions skip vendor attestation but must
 * reference an approved model risk management (MRM) record before their output can be used.
 */
public abstract class AbstractInternalRiskModelAdapter extends AbstractRiskModelAdapter {

    @Override
    protected final void validateModelSpecific(RiskModelInput input) {
        if (descriptor().origin() != ModelOrigin.INTERNAL) {
            throw new RiskModelValidationException(descriptor().modelId(), "adapter requires an INTERNAL descriptor");
        }
        requireApprovedModelGovernanceRecord(input);
        validateInternalPayload(input);
    }

    /**
     * Confirms the model version has a current MRM approval and is not in a monitoring breach.
     *
     * <p>TODO: implement lookup against the model inventory service.</p>
     */
    protected abstract void requireApprovedModelGovernanceRecord(RiskModelInput input);

    /** Internal payload specific checks. */
    protected abstract void validateInternalPayload(RiskModelInput input);
}
