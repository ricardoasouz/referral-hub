package io.github.ricardoasouz.referralhub.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import io.github.ricardoasouz.referralhub.IntegrationTestSupport;

/**
 * The published API description (Swagger UI reads it). Without this test a springdoc upgrade passes CI as long as
 * the application starts, even if the document is empty or broken.
 */
class OpenApiIntegrationTest extends IntegrationTestSupport {

    @Test
    void describesTheReferralApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Referral Hub API"))
                .andExpect(jsonPath("$.paths['/api/referrals'].post").exists())
                .andExpect(jsonPath("$.paths['/api/referrals'].get").exists())
                .andExpect(jsonPath("$.paths['/api/referrals/{id}'].get").exists());
    }

    @Test
    void servesSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
