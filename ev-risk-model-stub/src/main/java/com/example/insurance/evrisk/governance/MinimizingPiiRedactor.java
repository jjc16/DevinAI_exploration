package com.example.insurance.evrisk.governance;

import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.VehicleReference;

/**
 * Data minimization default: drops the policy token, which is not needed to score a vehicle, and
 * keeps the remaining pseudonymous fields.
 *
 * <p>TODO: extend with per signal minimization rules from the data classification catalogue
 * (for example dropping raw GPS derived signals before long term storage).</p>
 */
public class MinimizingPiiRedactor extends AbstractPiiRedactor {

    @Override
    public RiskModelInput redactForStorage(RiskModelInput input) {
        VehicleReference vehicle = input.vehicle();
        VehicleReference minimized = new VehicleReference(
                vehicle.vinToken(), null, vehicle.makeModel(), vehicle.modelYear(), vehicle.batteryChemistry());
        return new RiskModelInput(
                input.submissionId(),
                input.modelId(),
                input.modelVersion(),
                input.origin(),
                minimized,
                input.signals(),
                input.effectiveAt(),
                input.receivedAt(),
                input.correlationId());
    }
}
