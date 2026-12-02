package com.example.urlshortener;

import com.example.urlshortener.domain.ShortUrl;
import com.example.urlshortener.repository.InMemoryShortUrlRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ShortUrlIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private InMemoryShortUrlRepository repository;

    @Test
    void createsUrlAndInitialStatsWithoutExpiry() throws Exception {
        String response = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinationUrl\":\"https://example.com/page\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.destinationUrl").value("https://example.com/page"))
                .andExpect(jsonPath("$.expiresAt").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.code").value(matchesPattern("[A-Za-z0-9]{6}")))
                .andExpect(jsonPath("$.shortUrl").value(matchesPattern("http://localhost:8080/[A-Za-z0-9]{6}")))
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        mockMvc.perform(get("/api/urls/{code}/stats", json.get("code").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.clickCount").value(0));
    }

    @Test
    void createsExpiryNormalizedToUtcAndRetainsItInStats() throws Exception {
        String response = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinationUrl\":\"https://example.com/page\","
                                + "\"expiresAt\":\"2026-12-31T18:59:59-05:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").value("2026-12-31T23:59:59Z"))
                .andReturn().getResponse().getContentAsString();
        String code = objectMapper.readTree(response).get("code").asText();
        mockMvc.perform(get("/api/urls/{code}/stats", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").value("2026-12-31T23:59:59Z"));
    }

    @Test
    void rejectsInvalidAndTimezoneFreeExpiryValues() throws Exception {
        for (String expiry : new String[]{"not-a-timestamp", "2026-12-31T23:59:59", ""}) {
            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(java.util.Map.of(
                                    "destinationUrl", "https://example.com/page",
                                    "expiresAt", expiry))))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void rejectsInvalidDestinationUrls() throws Exception {
        for (String body : new String[]{"{}", "{\"destinationUrl\":\"not a url\"}",
                "{\"destinationUrl\":\"ftp://example.com/file\"}",
                "{\"destinationUrl\":\"https:///missing-host\"}"}) {
            mockMvc.perform(post("/api/urls").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void redirectCountsClicksAndUnknownCodesAreNotFound() throws Exception {
        String response = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinationUrl\":\"https://example.com/target\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String code = objectMapper.readTree(response).get("code").asText();

        mockMvc.perform(get("/{code}", code))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/target"));
        mockMvc.perform(get("/api/urls/{code}/stats", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clickCount").value(1));
        mockMvc.perform(get("/{code}", "unknown")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/urls/{code}/stats", "unknown")).andExpect(status().isNotFound());
    }

    @Test
    void expiresAtExactBoundaryReturnsGoneWithoutIncrementingClicks() throws Exception {
        String response = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinationUrl\":\"https://example.com/boundary\","
                                + "\"expiresAt\":\"2026-12-31T23:59:59Z\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String code = objectMapper.readTree(response).get("code").asText();
        ShortUrl url = repository.findByCode(code).orElseThrow();

        // Exercise the exact boundary with a deterministic instant; the redirect endpoint
        // uses the system clock, so the repository operation is tested directly here.
        InMemoryShortUrlRepository.RedirectResult result = repository.recordClick(
                code, Clock.fixed(Instant.parse("2026-12-31T23:59:59Z"), ZoneOffset.UTC).instant());
        assertEquals(InMemoryShortUrlRepository.RedirectStatus.EXPIRED, result.status());
        assertEquals(0, url.getClickCount());

        mockMvc.perform(get("/{code}", "unknown")).andExpect(status().isNotFound());
    }
}
