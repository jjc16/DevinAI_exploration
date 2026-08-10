package com.example.insurance.evrisk.governance;

import com.example.insurance.evrisk.domain.RiskModelInput;

/**
 * Template redactor. Token masking is final because it is a compliance control; subclasses decide
 * how payload level minimization is applied for their storage tier.
 */
public abstract class AbstractPiiRedactor implements PiiRedactor {

    private static final int VISIBLE_SUFFIX_LENGTH = 4;

    @Override
    public final String maskToken(String token) {
        if (token == null || token.isBlank()) {
            return "***";
        }
        if (token.length() <= VISIBLE_SUFFIX_LENGTH) {
            return "***";
        }
        return "***" + token.substring(token.length() - VISIBLE_SUFFIX_LENGTH);
    }

    @Override
    public abstract RiskModelInput redactForStorage(RiskModelInput input);
}
