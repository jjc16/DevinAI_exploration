package com.example.insurance.evrisk.model;

import com.example.insurance.evrisk.domain.ModelOrigin;
import java.util.Set;

/**
 * Registration metadata for a risk model. Owned by model governance: a submission is only
 * accepted when a descriptor exists and is {@code enabled}.
 *
 * @param modelId          stable model identifier used on the API surface
 * @param modelVersion     approved model version
 * @param origin           external or internal provenance
 * @param ownerScopes      OAuth2 scopes / authorities permitted to submit for this model
 * @param dataRetentionDays retention window applied to raw submissions for this model
 * @param enabled          {@code false} disables ingestion without removing the registration
 */
public record RiskModelDescriptor(
        String modelId,
        String modelVersion,
        ModelOrigin origin,
        Set<String> ownerScopes,
        int dataRetentionDays,
        boolean enabled) {
}
