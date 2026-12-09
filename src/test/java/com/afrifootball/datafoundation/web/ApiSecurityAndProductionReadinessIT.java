package com.afrifootball.datafoundation.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Locks in the current, deliberate security posture: this API is entirely public and
 * read-only (see README "Security model") - no {@code spring-boot-starter-security} is on
 * the classpath, and nothing here should ever require an {@code Authorization} header. If
 * a future change adds a write/admin endpoint, THAT is what should bring security in, and
 * these tests would need to change accordingly - not the other way around.
 */
class ApiSecurityAndProductionReadinessIT extends AbstractWebIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void readEndpointsAreReachableWithoutAnyAuthorizationHeader() throws Exception {
        // No .header(AUTHORIZATION, ...) anywhere below - this is the point of the test.
        mockMvc.perform(get("/api/v1/competitions")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/players").param("size", "1")).andExpect(status().isOk());
    }

    @Test
    void noEndpointEverRespondsWithAnAuthChallenge() throws Exception {
        mockMvc.perform(get("/api/v1/competitions"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(401))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(403));
    }

    @Test
    void actuatorHealthIsPublicAndUpWithoutAuth() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void notFoundResponseDoesNotLeakAStackTrace() throws Exception {
        mockMvc.perform(get("/api/v1/players/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(result -> {
                    String body = result.getResponse().getContentAsString();
                    assertThat(body).doesNotContain("at com.afrifootball")
                            .doesNotContain("Caused by")
                            .doesNotContain("java.lang.");
                });
    }

    @Test
    void searchPageSizeCannotExceedTheConfiguredMaximum() throws Exception {
        mockMvc.perform(get("/api/v1/players").param("size", "10000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size", lessThanOrEqualTo(100)));
    }

    @Test
    void swaggerAndOpenApiDocsArePubliclyReachable() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void crossOriginGetRequestsReceiveTheCorsHeader() throws Exception {
        mockMvc.perform(get("/api/v1/competitions").header("Origin", "https://example.com"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }

    /**
     * Regression test: {@code WebConfig}'s CORS mapping once allowed only GET, which silently
     * broke every real-browser submission to this POST endpoint while every other check in
     * this suite kept passing - MockMvc without an {@code Origin} header never exercises CORS
     * at all (there's nothing for the server to reject), which is exactly why that bug went
     * undetected until manual browser testing surfaced it. This sends the same
     * {@code Origin}/{@code Access-Control-Request-Method} headers a real browser's preflight
     * {@code OPTIONS} request would send.
     */
    @Test
    void corsPreflightAllowsPostToTheBingoAnswersEndpoint() throws Exception {
        mockMvc.perform(options("/api/v1/bingo/sessions/1/answers")
                        .header("Origin", "https://example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")));
    }
}
