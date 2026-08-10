package com.example.insurance.evrisk.model;

import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskScore;
import com.example.insurance.evrisk.error.RiskModelValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Template implementation shared by every adapter. Subclasses implement only the model specific
 * steps; the common contract checks (origin match, enablement, signal presence) live here so that
 * they cannot be forgotten by a new integration.
 */
public abstract class AbstractRiskModelAdapter implements RiskModelAdapter {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public final void validate(RiskModelInput input) {
        RiskModelDescriptor descriptor = descriptor();
        if (!descriptor.enabled()) {
            throw new RiskModelValidationException(descriptor.modelId(), "model is disabled for ingestion");
        }
        if (input.origin() != descriptor.origin()) {
            throw new RiskModelValidationException(
                    descriptor.modelId(),
                    "submission origin %s does not match registered origin %s"
                            .formatted(input.origin(), descriptor.origin()));
        }
        if (input.signals() == null || input.signals().isEmpty()) {
            throw new RiskModelValidationException(descriptor.modelId(), "at least one risk signal is required");
        }
        validateModelSpecific(input);
    }

    /** Model specific validation hook. Implementations must not log signal values (PII risk). */
    protected abstract void validateModelSpecific(RiskModelInput input);

    @Override
    public abstract RiskScore score(RiskModelInput input);
}
