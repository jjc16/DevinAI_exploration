package com.example.insurance.evrisk.api.dto;

import com.example.insurance.evrisk.domain.RiskSignal;
import com.example.insurance.evrisk.domain.RiskSignalCategory;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "One normalized measurement produced by a risk model")
public record RiskSignalDto(
        @Schema(example = "battery.state_of_health")
        @NotBlank @Size(max = 128) @Pattern(regexp = "^[a-z0-9]+(?:[._][a-z0-9]+)*$",
                message = "must be a lower case dotted signal name")
        String name,

        @NotNull RiskSignalCategory category,

        @Schema(example = "0.92")
        @NotNull @DecimalMin("-1000000") @DecimalMax("1000000")
        BigDecimal value,

        @Schema(example = "ratio")
        @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9/_%-]{1,32}$", message = "unsupported unit")
        String unit,

        @Schema(example = "0.87")
        @DecimalMin("0.0") @DecimalMax("1.0")
        BigDecimal confidence,

        @NotNull @PastOrPresent Instant observedAt) {

    public RiskSignal toDomain() {
        return new RiskSignal(name, category, value, unit, confidence, observedAt);
    }
}
