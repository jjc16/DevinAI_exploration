package com.example.insurance.evrisk.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.insurance.evrisk.security.AuthorityNames;
import com.example.insurance.evrisk.support.TestSubmissions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RiskAssessmentApiTest {

    private static final String PATH = "/api/v1/ev-risk/assessments/";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsAnonymousRead() throws Exception {
        mockMvc.perform(get(PATH + TestSubmissions.VIN_TOKEN)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = AuthorityNames.SUBMIT_EXTERNAL)
    void rejectsReadWithoutAssessmentScope() throws Exception {
        mockMvc.perform(get(PATH + TestSubmissions.VIN_TOKEN)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = AuthorityNames.READ_ASSESSMENT)
    void reportsAggregationAsNotImplemented() throws Exception {
        mockMvc.perform(get(PATH + TestSubmissions.VIN_TOKEN)).andExpect(status().isNotImplemented());
    }

    /** TODO: assert the aggregated payload once a concrete aggregation strategy ships. */
    @Test
    @WithMockUser(authorities = AuthorityNames.READ_ASSESSMENT)
    void returnsAggregatedAssessment() {
        // Pending: stub RiskAggregationService with a concrete strategy and assert score, band and
        // per model contributions.
    }
}
