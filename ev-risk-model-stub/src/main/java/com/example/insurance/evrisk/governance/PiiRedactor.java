package com.example.insurance.evrisk.governance;

import com.example.insurance.evrisk.domain.RiskModelInput;

/**
 * Data privacy boundary. Everything leaving the service towards logs, audit records or downstream
 * analytics passes through a redactor first.
 */
public interface PiiRedactor {

    /** Returns a log safe rendering of a pseudonymous token. */
    String maskToken(String token);

    /** Returns a copy of the submission safe for persistence in non privileged stores. */
    RiskModelInput redactForStorage(RiskModelInput input);
}
