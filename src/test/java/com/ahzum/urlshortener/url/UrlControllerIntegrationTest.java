package com.ahzum.urlshortener.url;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ahzum.urlshortener.click.ClickRepository;
import com.ahzum.urlshortener.support.PostgresIntegrationTest;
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

    @Test
    void createsFetchesAndRedirectsShortUrl() throws Exception {
        String response = mockMvc.perform(post("/api/v1/urls")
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

        ShortUrl shortUrl = shortUrlRepository.findByShortCodeAndDeletedAtIsNull(shortCode).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(clickRepository.countByShortUrlId(shortUrl.getId())).isEqualTo(1);
    }

    @Test
    void rejectsInvalidOriginalUrl() throws Exception {
        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\":\"ftp://example.com/file\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("originalUrl must use http or https"));
    }
}
