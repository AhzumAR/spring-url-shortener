package com.ahzum.urlshortener.analytics;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ahzum.urlshortener.support.PostgresIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AnalyticsControllerIntegrationTest extends PostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void returnsOwnerAnalyticsForRedirectedUrl() throws Exception {
        String ownerToken = registerAndLogin("analytics-owner@example.com");
        String otherToken = registerAndLogin("analytics-other@example.com");

        String shortCode = createUrl(ownerToken, "https://example.com/analytics");

        mockMvc.perform(get("/{shortCode}", shortCode)
                        .header("User-Agent", "Mozilla/5.0 Chrome/125.0 Safari/537.36")
                        .header("Referer", "https://referrer.example/article")
                        .header("X-Country-Code", "US"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/analytics"));

        mockMvc.perform(get("/{shortCode}", shortCode)
                        .header("User-Agent", "Mozilla/5.0 (iPhone) Version/17.0 Mobile Safari/604.1")
                        .header("X-Country-Code", "CA"))
                .andExpect(status().isFound());

        mockMvc.perform(get("/api/v1/urls/{shortCode}/analytics", shortCode)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortCode").value(shortCode))
                .andExpect(jsonPath("$.totalClicks").value(2))
                .andExpect(jsonPath("$.clicksByDay[0].label", matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.clicksByDay[0].clicks").value(2))
                .andExpect(jsonPath("$.topReferrers[*].label", containsInAnyOrder("Direct", "https://referrer.example/article")))
                .andExpect(jsonPath("$.countries[*].label", containsInAnyOrder("CA", "US")))
                .andExpect(jsonPath("$.devices[*].label", containsInAnyOrder("Desktop", "Mobile")))
                .andExpect(jsonPath("$.browsers[*].label", containsInAnyOrder("Chrome", "Safari")));

        mockMvc.perform(get("/api/v1/urls/{shortCode}/analytics", shortCode)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
    }

    private String createUrl(String token, String originalUrl) throws Exception {
        String response = mockMvc.perform(post("/api/v1/urls")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\":\"" + originalUrl + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("shortCode").asText();
    }

    private String registerAndLogin(String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated());

        String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode json = objectMapper.readTree(loginResponse);
        return json.get("accessToken").asText();
    }
}
