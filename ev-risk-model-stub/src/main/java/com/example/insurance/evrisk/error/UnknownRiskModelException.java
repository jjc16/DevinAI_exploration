package com.example.insurance.evrisk.error;

import com.example.insurance.evrisk.domain.ModelOrigin;

/** Raised when no adapter is registered for a model id / origin pair. Maps to HTTP 404. */
public class UnknownRiskModelException extends RuntimeException {

    public UnknownRiskModelException(String modelId, ModelOrigin origin) {
        super("no %s risk model adapter registered for id %s".formatted(origin, modelId));
    }
}
