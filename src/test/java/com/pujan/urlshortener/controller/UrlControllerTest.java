package com.pujan.urlshortener.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pujan.urlshortener.repository.UrlMappingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:url_api_tests",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class UrlControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UrlMappingRepository repository;

    @BeforeEach
    void resetDatabase() {
        repository.deleteAll();
    }

    private String shorten(String url) throws Exception {
        String body = objectMapper.writeValueAsString(
                Map.of("longUrl", url)
        );

        String response = mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.longUrl").value(url))
                .andExpect(jsonPath("$.shortUrl").isString())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response)
                .get("shortUrl").asText();
    }

    @Test
    void createsShortUrl() throws Exception {
        String shortUrl = shorten("https://example.com/articles");

        assertTrue(shortUrl.startsWith("http://localhost:8080/"));
        assertEquals(1, repository.count());
    }

    @Test
    void reusesExistingShortUrl() throws Exception {
        String first = shorten("https://example.com");
        String second = shorten("https://example.com");

        assertEquals(first, second);
        assertEquals(1, repository.count());
    }

    @Test
    void generatesDifferentCodesForDifferentUrls() throws Exception {
        String first = shorten("https://example.com/first");
        String second = shorten("https://example.com/second");

        assertNotEquals(first, second);
        assertEquals(2, repository.count());
    }

    @Test
    void redirectsToOriginalUrl() throws Exception {
        String original = "https://example.com/articles?q=java#intro";
        String path = URI.create(shorten(original)).getPath();

        mvc.perform(get(path))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", original));
    }

    @Test
    void incrementsClickCountAfterRedirects() throws Exception {
        String path = URI.create(
                shorten("https://example.com")
        ).getPath();

        mvc.perform(get(path))
                .andExpect(status().isFound());

        mvc.perform(get(path))
                .andExpect(status().isFound());

        String code = path.substring(1);

        assertEquals(2, repository.findByShortCode(code)
                .orElseThrow().getClickCount());
    }

    @Test
    void countsEveryConcurrentRedirect() throws Exception {
        String path = URI.create(
                shorten("https://example.com/concurrent-clicks")
        ).getPath();

        int requests = 24;

        ExecutorService executor = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<Integer>> futures = new ArrayList<>();

            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    start.await();

                    return mvc.perform(get(path))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                }));
            }

            start.countDown();

            for (Future<Integer> future : futures) {
                assertEquals(302, future.get(20, TimeUnit.SECONDS));
            }

            assertEquals(requests,
                    repository.findByShortCode(path.substring(1))
                            .orElseThrow().getClickCount());

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void incrementsOnlyRequestedUrl() throws Exception {
        String first = URI.create(
                shorten("https://example.com/first")
        ).getPath();

        String second = URI.create(
                shorten("https://example.com/second")
        ).getPath();

        mvc.perform(get(first))
                .andExpect(status().isFound());

        assertEquals(1, repository.findByShortCode(first.substring(1))
                .orElseThrow().getClickCount());

        assertEquals(0, repository.findByShortCode(second.substring(1))
                .orElseThrow().getClickCount());
    }

    @Test
    void unknownCodeDoesNotChangeExistingCounts() throws Exception {
        String path = URI.create(
                shorten("https://example.com")
        ).getPath();

        mvc.perform(get("/UnknownCode123"))
                .andExpect(status().isNotFound());

        assertEquals(0, repository.findByShortCode(path.substring(1))
                .orElseThrow().getClickCount());
    }

    @Test
    void returnsStructuredValidationError() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed."))
                .andExpect(jsonPath("$.details").isNotEmpty());
    }

    @Test
    void returnsStructuredMalformedJsonError() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST_BODY"))
                .andExpect(jsonPath("$.message")
                        .value("Request body must contain valid JSON."))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void returnsStructuredNotFoundError() throws Exception {
        mvc.perform(get("/MissingUrl999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("URL_NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value("The requested short URL was not found."))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void rejectsJsonArrayRequestBodies() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST_BODY"));

        assertEquals(0, repository.count());
    }

    @Test
    void rejectsObjectInsteadOfUrlString() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("longUrl", Map.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_REQUEST_BODY"));

        assertEquals(0, repository.count());
    }

    @Test
    void servesFrontendPage() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk());

        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("shorten-form")));
    }

    @Test
    void servesFrontendStylesheet() throws Exception {
        mvc.perform(get("/styles.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(".card")));
    }

    @Test
    void servesFrontendJavaScript() throws Exception {
        mvc.perform(get("/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("/api/shorten")));
    }

    @Test
    void startsWithZeroClicks() throws Exception {
        String path = URI.create(
                shorten("https://example.com")
        ).getPath();

        assertEquals(0, repository.findByShortCode(path.substring(1))
                .orElseThrow().getClickCount());
    }

    @Test
    void returnsNotFoundForUnknownCode() throws Exception {
        mvc.perform(get("/UnknownCode123"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsMissingUrl() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
    }

    @Test
    void rejectsBlankUrl() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"longUrl\":\" \"}"))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
    }

    @Test
    void rejectsUnsupportedScheme() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"longUrl\":\"ftp://example.com\"}"))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken"))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
    }

    @Test
    void rejectsOversizedUrl() throws Exception {
        String original = "https://example.com/" + "a".repeat(2048);

        String body = objectMapper.writeValueAsString(
                Map.of("longUrl", original)
        );

        mvc.perform(post("/api/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        assertEquals(0, repository.count());
    }
}
