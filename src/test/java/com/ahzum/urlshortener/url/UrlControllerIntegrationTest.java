package com.ahzum.urlshortener.url;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ahzum.urlshortener.click.ClickRepository;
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
class UrlControllerIntegrationTest extends PostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private ClickRepository clickRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void servesStaticFrontendWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ahzum Links")));
    }

    @Test
    void createsFetchesAndRedirectsShortUrl() throws Exception {
        String token = registerAndLogin("owner-one@example.com");

        String response = mockMvc.perform(post("/api/v1/urls")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\":\"https://example.com/long/path\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode", matchesPattern("[0-9A-Za-z]{7}")))
                .andExpect(jsonPath("$.shortUrl", matchesPattern("http://localhost/[0-9A-Za-z]{7}")))
                .andExpect(jsonPath("$.originalUrl").value("https://example.com/long/path"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String shortCode = response.replaceAll(".*\"shortCode\":\"([0-9A-Za-z]+)\".*", "$1");

        mockMvc.perform(get("/api/v1/urls/{shortCode}", shortCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortCode").value(shortCode));

        mockMvc.perform(get("/{shortCode}", shortCode).header("User-Agent", "JUnit").header("Referer", "https://ref.example"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/long/path"));

        mockMvc.perform(head("/{shortCode}", shortCode))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/long/path"));

        ShortUrl shortUrl = shortUrlRepository.findByShortCodeAndDeletedAtIsNull(shortCode).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(clickRepository.countByShortUrlId(shortUrl.getId())).isEqualTo(1);
    }

    @Test
    void rejectsInvalidOriginalUrl() throws Exception {
        String token = registerAndLogin("invalid-url-owner@example.com");

        mockMvc.perform(post("/api/v1/urls")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\":\"ftp://example.com/file\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("originalUrl must use http or https"));
    }

    @Test
    void requiresAuthenticationToCreateUrl() throws Exception {
        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\":\"https://example.com/no-auth\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rateLimitsCreateRequestsPerClientIp() throws Exception {
        String token = registerAndLogin("rate-limited-owner@example.com");

        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/v1/urls")
                            .header("Authorization", "Bearer " + token)
                            .header("X-Forwarded-For", "203.0.113.10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"originalUrl\":\"https://example.com/rate-limit-" + i + "\"}"))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/v1/urls")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "203.0.113.10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\":\"https://example.com/rate-limit-over\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value("Rate limit exceeded for URL creation"));
    }

    @Test
    void listsAndDeletesOnlyOwnedUrls() throws Exception {
        String ownerToken = registerAndLogin("owner-two@example.com");
        String otherToken = registerAndLogin("other-user@example.com");

        String response = mockMvc.perform(post("/api/v1/urls")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\":\"https://example.com/owned\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String shortCode = objectMapper.readTree(response).get("shortCode").asText();

        mockMvc.perform(get("/api/v1/urls/me").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].shortCode").value(shortCode));

        mockMvc.perform(delete("/api/v1/urls/{shortCode}", shortCode).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/urls/{shortCode}", shortCode).header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/urls/{shortCode}", shortCode))
                .andExpect(status().isNotFound());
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
