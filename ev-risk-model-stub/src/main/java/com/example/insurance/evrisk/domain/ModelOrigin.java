package com.example.insurance.evrisk.domain;

/** Provenance of a risk model submission. Drives authorization and audit classification. */
public enum ModelOrigin {
    /** Model operated by a third party (telematics vendor, OEM, data broker). */
    EXTERNAL,
    /** Model operated inside the carrier (actuarial, claims, underwriting analytics). */
    INTERNAL
}
