package com.example.insurance.evrisk.model;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.error.RiskModelValidationException;

/**
 * Base class for third party models. Adds the extra controls required for data crossing the
 * carrier boundary: vendor attestation of the payload and staleness limits on observations.
 */
public abstract class AbstractExternalRiskModelAdapter extends AbstractRiskModelAdapter {

    @Override
    protected final void validateModelSpecific(RiskModelInput input) {
        if (descriptor().origin() != ModelOrigin.EXTERNAL) {
            throw new RiskModelValidationException(descriptor().modelId(), "adapter requires an EXTERNAL descriptor");
        }
        verifyVendorAttestation(input);
        enforceFreshnessPolicy(input);
        validateVendorPayload(input);
    }

    /**
     * Verifies the vendor signature / attestation carried by the submission.
     *
     * <p>TODO: implement detached JWS verification against the vendor key registered in the
     * carrier key management service.</p>
     */
    protected abstract void verifyVendorAttestation(RiskModelInput input);

    /**
     * Rejects observations older than the contractual data freshness window.
     *
     * <p>TODO: implement using the vendor data sharing agreement window.</p>
     */
    protected abstract void enforceFreshnessPolicy(RiskModelInput input);

    /** Vendor payload specific checks (required signals, unit ranges, taxonomy mapping). */
    protected abstract void validateVendorPayload(RiskModelInput input);
}
