package com.example.insurance.evrisk.api.dto;

import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.domain.RiskModelInput;
import com.example.insurance.evrisk.domain.RiskSignal;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

@Schema(description = "Risk model submission payload; identical shape for external and internal models")
public record RiskModelSubmissionRequest(
        @Schema(description = "Caller generated idempotency key", example = "b2f5a5b6-1f1d-4f1e-8a55-0f1f2a3b4c5d")
        @NotBlank @Size(max = 64) @Pattern(regexp = "^[A-Za-z0-9._:-]{8,64}$",
                message = "must be an opaque idempotency key")
        String submissionId,

        @Schema(example = "vendor.telematics.battery-health")
        @NotBlank @Size(max = 128) @Pattern(regexp = "^[a-z0-9]+(?:[.-][a-z0-9]+)*$",
                message = "must be a lower case dotted model id")
        String modelId,

        @Schema(example = "2.4.1")
        @NotBlank @Size(max = 32) @Pattern(regexp = "^\\d+\\.\\d+\\.\\d+(?:[-+][A-Za-z0-9.]+)?$",
                message = "must be a semantic version")
        String modelVersion,

        @NotNull @Valid VehicleReferenceDto vehicle,

        @NotEmpty @Size(max = 200) @Valid List<RiskSignalDto> signals,

        @Schema(description = "Business effective time of the submission")
        @NotNull Instant effectiveAt) {

    public RiskModelInput toDomain(ModelOrigin origin, Instant receivedAt, String correlationId) {
        List<RiskSignal> domainSignals = signals.stream().map(RiskSignalDto::toDomain).toList();
        return new RiskModelInput(
                submissionId,
                modelId,
                modelVersion,
                origin,
                vehicle.toDomain(),
                domainSignals,
                effectiveAt,
                receivedAt,
                correlationId);
    }
}
