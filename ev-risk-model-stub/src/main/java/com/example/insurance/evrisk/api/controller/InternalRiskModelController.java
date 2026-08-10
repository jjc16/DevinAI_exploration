package com.example.insurance.evrisk.api.controller;

import com.example.insurance.evrisk.api.dto.RiskModelSubmissionRequest;
import com.example.insurance.evrisk.api.dto.SubmissionReceiptResponse;
import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.ingestion.RiskModelIngestionService;
import com.example.insurance.evrisk.security.AuthorityNames;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Clock;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/v1/ev-risk/internal/submissions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Internal risk models", description = "Ingestion of carrier owned EV risk model output")
public class InternalRiskModelController extends AbstractRiskModelSubmissionController {

    public InternalRiskModelController(RiskModelIngestionService ingestionService, Clock clock) {
        super(ingestionService, clock);
    }

    @Override
    protected ModelOrigin origin() {
        return ModelOrigin.INTERNAL;
    }

    @Operation(
            summary = "Submit internal risk model output",
            description = """
                    Accepts one carrier model submission. Internal models must reference an approved
                    model risk management record. Requires the ev-risk.submit.internal scope.""")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Submission accepted for processing"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @Content),
        @ApiResponse(responseCode = "403", description = "Insufficient scope", content = @Content),
        @ApiResponse(responseCode = "404", description = "No adapter registered for the model", content = @Content),
        @ApiResponse(responseCode = "422", description = "Model specific validation failed", content = @Content)
    })
    @PreAuthorize("hasAuthority('" + AuthorityNames.SUBMIT_INTERNAL + "')")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SubmissionReceiptResponse> submit(@Valid @RequestBody RiskModelSubmissionRequest request) {
        return handleSubmission(request);
    }
}
