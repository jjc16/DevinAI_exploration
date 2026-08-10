package com.example.insurance.evrisk.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.insurance.evrisk.security.AuthorityNames;
import com.example.insurance.evrisk.support.TestSubmissions;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Contract tests for the submission endpoints. They assert the security and validation guardrails,
 * which are implemented, rather than model behaviour, which is intentionally abstract.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RiskModelSubmissionApiTest {

    private static final String EXTERNAL_PATH = "/api/v1/ev-risk/external/submissions";
    private static final String INTERNAL_PATH = "/api/v1/ev-risk/internal/submissions";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void rejectsAnonymousSubmission() throws Exception {
        mockMvc.perform(post(EXTERNAL_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(TestSubmissions.valid("vendor.telematics.battery-health"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = AuthorityNames.SUBMIT_INTERNAL)
    void rejectsExternalSubmissionWithInternalScopeOnly() throws Exception {
        mockMvc.perform(post(EXTERNAL_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(TestSubmissions.valid("vendor.telematics.battery-health"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = AuthorityNames.SUBMIT_EXTERNAL)
    void rejectsRawVehicleIdentifier() throws Exception {
        mockMvc.perform(post(EXTERNAL_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(TestSubmissions.withRawVin("vendor.telematics.battery-health"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = AuthorityNames.SUBMIT_EXTERNAL)
    void returnsNotFoundWhenNoAdapterIsRegistered() throws Exception {
        mockMvc.perform(post(EXTERNAL_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(TestSubmissions.valid("vendor.telematics.battery-health"))))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = AuthorityNames.SUBMIT_INTERNAL)
    void returnsNotFoundForUnregisteredInternalModel() throws Exception {
        mockMvc.perform(post(INTERNAL_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(TestSubmissions.valid("carrier.claims.repair-cost"))))
                .andExpect(status().isNotFound());
    }

    /** TODO: assert 202 and the receipt payload once a concrete adapter ships. */
    @Test
    @WithMockUser(authorities = AuthorityNames.SUBMIT_EXTERNAL)
    void acceptsSubmissionForRegisteredAdapter() {
        // Pending: register a concrete AbstractExternalRiskModelAdapter in a @TestConfiguration and
        // assert HTTP 202 plus idempotent replay behaviour.
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
