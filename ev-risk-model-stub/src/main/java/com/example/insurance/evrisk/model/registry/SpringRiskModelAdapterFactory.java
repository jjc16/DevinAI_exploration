package com.example.insurance.evrisk.model.registry;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.model.RiskModelAdapter;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Discovers every {@link RiskModelAdapter} bean on the classpath and indexes it by
 * {@code (modelId, origin)}. A new model integration therefore only requires a new adapter bean,
 * with no change to the API or aggregation layers.
 */
@Component
public class SpringRiskModelAdapterFactory extends AbstractRiskModelAdapterFactory {

    private final Map<String, RiskModelAdapter> adaptersByKey;

    public SpringRiskModelAdapterFactory(ObjectProvider<RiskModelAdapter> adapters) {
        this.adaptersByKey = adapters.orderedStream()
                .collect(Collectors.toUnmodifiableMap(
                        adapter -> key(adapter.descriptor().modelId(), adapter.descriptor().origin()),
                        Function.identity()));
    }

    @Override
    public Optional<RiskModelAdapter> find(String modelId, ModelOrigin origin) {
        return Optional.ofNullable(adaptersByKey.get(key(modelId, origin)));
    }

    private static String key(String modelId, ModelOrigin origin) {
        return origin.name() + ':' + modelId;
    }
}
