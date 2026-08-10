package com.example.insurance.evrisk.governance;

/** Audit taxonomy retained for insurance/financial services record keeping requirements. */
public enum AuditEventType {
    SUBMISSION_RECEIVED,
    SUBMISSION_ACCEPTED,
    SUBMISSION_REJECTED,
    AGGREGATION_REQUESTED,
    AGGREGATION_COMPLETED,
    ACCESS_DENIED
}
