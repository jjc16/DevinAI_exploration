package com.example.insurance.evrisk.error;

/** Raised when a submission violates a model specific invariant. Maps to HTTP 422. */
public class RiskModelValidationException extends RuntimeException {

    private final String modelId;

    public RiskModelValidationException(String modelId, String reason) {
        super("model %s rejected the submission: %s".formatted(modelId, reason));
        this.modelId = modelId;
    }

    public String modelId() {
        return modelId;
    }
}
