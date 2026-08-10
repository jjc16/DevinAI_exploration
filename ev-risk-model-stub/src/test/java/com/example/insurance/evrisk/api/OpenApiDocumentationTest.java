package com.example.insurance.evrisk.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publishesBothIngestionSurfaces() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/ev-risk/external/submissions'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/ev-risk/internal/submissions'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/ev-risk/assessments/{vinToken}'].get").exists())
                .andExpect(jsonPath("$.components.securitySchemes['oauth2-jwt'].scheme").value("bearer"));
    }
}
