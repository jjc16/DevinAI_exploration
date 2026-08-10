package com.example.insurance.evrisk.security;

/** Authorities derived from OAuth2 scopes. Least privilege: submit and read are separate scopes. */
public final class AuthorityNames {

    public static final String SUBMIT_EXTERNAL = "SCOPE_ev-risk.submit.external";
    public static final String SUBMIT_INTERNAL = "SCOPE_ev-risk.submit.internal";
    public static final String READ_ASSESSMENT = "SCOPE_ev-risk.assessment.read";

    private AuthorityNames() {
    }
}
