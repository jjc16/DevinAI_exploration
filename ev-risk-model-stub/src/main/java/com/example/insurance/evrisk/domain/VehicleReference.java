package com.example.insurance.evrisk.domain;

/**
 * Pseudonymized vehicle identity. The stub never accepts a raw VIN or any policyholder
 * identifier: callers must supply an upstream token so that PII stays outside this service.
 *
 * @param vinToken       tokenized vehicle identifier issued by the tokenization service
 * @param policyToken    tokenized policy identifier, {@code null} for pre-bind quoting flows
 * @param makeModel      non identifying make/model descriptor
 * @param modelYear      vehicle model year
 * @param batteryChemistry battery chemistry descriptor (for example {@code LFP}, {@code NMC})
 */
public record VehicleReference(
        String vinToken,
        String policyToken,
        String makeModel,
        Integer modelYear,
        String batteryChemistry) {
}
