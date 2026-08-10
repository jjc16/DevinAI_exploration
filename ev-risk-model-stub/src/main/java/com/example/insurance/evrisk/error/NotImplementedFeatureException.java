package com.example.insurance.evrisk.error;

/**
 * Raised by stub components whose concrete behaviour is intentionally deferred. Maps to HTTP 501
 * so that integrating teams get an unambiguous signal instead of a silent default.
 */
public class NotImplementedFeatureException extends RuntimeException {

    public NotImplementedFeatureException(String feature) {
        super("%s is not implemented in the risk model stub".formatted(feature));
    }
}
