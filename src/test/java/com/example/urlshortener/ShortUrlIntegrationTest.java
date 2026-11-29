package com.example.urlshortener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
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

    @Test
    void createsUrlAndInitialStats() throws Exception {
        String response = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinationUrl\":\"https://example.com/page\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.destinationUrl").value("https://example.com/page"))
                .andExpect(jsonPath("$.code").value(matchesPattern("[A-Za-z0-9]{6}")))
                .andExpect(jsonPath("$.shortUrl").value(matchesPattern("http://localhost:8080/[A-Za-z0-9]{6}")))
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);
        mockMvc.perform(get("/api/urls/{code}/stats", json.get("code").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clickCount").value(0));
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
}
