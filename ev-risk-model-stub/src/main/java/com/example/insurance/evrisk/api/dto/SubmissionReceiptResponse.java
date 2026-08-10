package com.example.insurance.evrisk.api.dto;

import com.example.insurance.evrisk.domain.SubmissionReceipt;
import com.example.insurance.evrisk.domain.SubmissionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Acknowledgement that a submission was accepted for processing")
public record SubmissionReceiptResponse(
        String submissionId, SubmissionStatus status, Instant acceptedAt, boolean duplicate) {

    public static SubmissionReceiptResponse from(SubmissionReceipt receipt) {
        return new SubmissionReceiptResponse(
                receipt.submissionId(), receipt.status(), receipt.acceptedAt(), receipt.duplicate());
    }
}
