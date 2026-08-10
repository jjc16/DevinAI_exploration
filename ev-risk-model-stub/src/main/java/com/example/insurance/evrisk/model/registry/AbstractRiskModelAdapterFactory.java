package com.example.insurance.evrisk.model.registry;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.error.UnknownRiskModelException;
import com.example.insurance.evrisk.model.RiskModelAdapter;
import java.util.Optional;

/**
 * Factory template. {@link #require(String, ModelOrigin)} is final so that every implementation
 * fails closed with the same error semantics for unregistered models.
 */
public abstract class AbstractRiskModelAdapterFactory implements RiskModelAdapterFactory {

    @Override
    public final RiskModelAdapter require(String modelId, ModelOrigin origin) {
        return find(modelId, origin).orElseThrow(() -> new UnknownRiskModelException(modelId, origin));
    }

    @Override
    public abstract Optional<RiskModelAdapter> find(String modelId, ModelOrigin origin);
}
