package com.example.insurance.evrisk.api.dto;

import com.example.insurance.evrisk.domain.VehicleReference;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Vehicle identity as accepted on the wire. Only tokens are accepted: the {@code tok_} pattern makes
 * an accidental raw VIN or policy number a validation error rather than a privacy incident.
 */
@Schema(description = "Pseudonymized vehicle reference; raw VINs and policy numbers are rejected")
public record VehicleReferenceDto(
        @Schema(example = "tok_9f2c41ab77de")
        @NotBlank @Pattern(regexp = "^tok_[A-Za-z0-9]{8,60}$",
                message = "must be a tokenized vehicle identifier issued by the tokenization service")
        String vinToken,

        @Schema(example = "tok_polc84f1de23a")
        @Pattern(regexp = "^tok_[A-Za-z0-9]{8,60}$",
                message = "must be a tokenized policy identifier issued by the tokenization service")
        String policyToken,

        @Schema(example = "GenericEV Model S")
        @Size(max = 96) String makeModel,

        @Schema(example = "2024")
        @Min(1990) @Max(2100) Integer modelYear,

        @Schema(example = "LFP")
        @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9-]{0,32}$", message = "unsupported battery chemistry code")
        String batteryChemistry) {

    public VehicleReference toDomain() {
        return new VehicleReference(vinToken, policyToken, makeModel, modelYear, batteryChemistry);
    }
}
