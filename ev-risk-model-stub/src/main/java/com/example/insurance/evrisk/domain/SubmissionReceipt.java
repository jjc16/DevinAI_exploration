package com.example.insurance.evrisk.domain;

import java.time.Instant;

/**
 * Acknowledgement returned to a caller after a submission is accepted for processing.
 *
 * @param submissionId caller supplied idempotency key
 * @param status       lifecycle status of the submission
 * @param acceptedAt   time the submission was accepted
 * @param duplicate    {@code true} when the submission id was already processed
 */
public record SubmissionReceipt(String submissionId, SubmissionStatus status, Instant acceptedAt, boolean duplicate) {
}
