package com.example.insurance.evrisk.api.controller;

import com.example.insurance.evrisk.api.dto.RiskModelSubmissionRequest;
import com.example.insurance.evrisk.api.dto.SubmissionReceiptResponse;
import com.example.insurance.evrisk.domain.ModelOrigin;
import com.example.insurance.evrisk.ingestion.RiskModelIngestionService;
import com.example.insurance.evrisk.security.AuthorityNames;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping(path = "/api/v1/ev-risk/external/submissions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "External risk models", description = "Ingestion of third party (vendor) EV risk model output")
public class ExternalRiskModelController extends AbstractRiskModelSubmissionController {

    public ExternalRiskModelController(RiskModelIngestionService ingestionService, Clock clock) {
        super(ingestionService, clock);
    }

    @Override
    protected ModelOrigin origin() {
        return ModelOrigin.EXTERNAL;
    }

    @Operation(
            summary = "Submit external risk model output",
            description = """
                    Accepts one vendor model submission. The submission is validated by the adapter
                    registered for the model id, deduplicated on submissionId, minimized and audited.
                    Requires the ev-risk.submit.external scope.""")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Submission accepted for processing"),
        @ApiResponse(responseCode = "400", description = "Malformed request", content = @io.swagger.v3.oas.annotations.media.Content),
        @ApiResponse(responseCode = "401", description = "Missing or invalid access token", content = @io.swagger.v3.oas.annotations.media.Content),
        @ApiResponse(responseCode = "403", description = "Insufficient scope", content = @io.swagger.v3.oas.annotations.media.Content),
        @ApiResponse(responseCode = "404", description = "No adapter registered for the model", content = @io.swagger.v3.oas.annotations.media.Content),
        @ApiResponse(responseCode = "422", description = "Model specific validation failed", content = @io.swagger.v3.oas.annotations.media.Content),
        @ApiResponse(responseCode = "429", description = "Client rate limit exceeded", content = @io.swagger.v3.oas.annotations.media.Content)
    })
    @PreAuthorize("hasAuthority('" + AuthorityNames.SUBMIT_EXTERNAL + "')")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SubmissionReceiptResponse> submit(@Valid @RequestBody RiskModelSubmissionRequest request) {
        return handleSubmission(request);
    }
}
