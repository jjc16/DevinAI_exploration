package com.example.insurance.evrisk.model.registry;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.model.RiskModelAdapter;
import java.util.Optional;

/** Factory contract resolving the adapter registered for a model id and origin. */
public interface RiskModelAdapterFactory {

    Optional<RiskModelAdapter> find(String modelId, ModelOrigin origin);

    /**
     * @throws com.example.insurance.evrisk.error.UnknownRiskModelException when no adapter is registered
     */
    RiskModelAdapter require(String modelId, ModelOrigin origin);
}
