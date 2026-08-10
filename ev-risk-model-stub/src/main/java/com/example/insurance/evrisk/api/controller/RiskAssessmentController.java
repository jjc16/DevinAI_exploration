package com.example.insurance.evrisk.api.controller;

import com.example.insurance.evrisk.aggregation.RiskAggregationService;
import com.example.insurance.evrisk.api.dto.AggregatedRiskAssessmentResponse;
import com.example.insurance.evrisk.domain.AggregatedRiskAssessment;
import com.example.insurance.evrisk.security.AuthorityNames;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping(path = "/api/v1/ev-risk/assessments", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Aggregated assessments", description = "Read aggregated EV risk assessments")
public class RiskAssessmentController {

    private final RiskAggregationService aggregationService;

    public RiskAssessmentController(RiskAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @Operation(
            summary = "Aggregate the submissions held for one vehicle",
            description = """
                    Combines the eligible external and internal submissions for a tokenized vehicle
                    using the requested aggregation strategy (or the configured default). Returns 501
                    while the aggregation strategies are stubs. Requires the ev-risk.assessment.read
                    scope.""")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Aggregated assessment"),
        @ApiResponse(responseCode = "403", description = "Insufficient scope", content = @Content),
        @ApiResponse(responseCode = "501", description = "Aggregation strategy not implemented", content = @Content)
    })
    @PreAuthorize("hasAuthority('" + AuthorityNames.READ_ASSESSMENT + "')")
    @GetMapping("/{vinToken}")
    public AggregatedRiskAssessmentResponse assess(
            @PathVariable @Pattern(regexp = "^tok_[A-Za-z0-9]{8,60}$", message = "must be a tokenized vehicle identifier")
            String vinToken,
            @RequestParam(required = false) @Size(max = 64) String strategyId) {
        AggregatedRiskAssessment assessment = aggregationService.assess(vinToken, strategyId);
        return AggregatedRiskAssessmentResponse.from(assessment);
    }
}
