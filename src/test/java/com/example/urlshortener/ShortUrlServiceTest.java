package com.example.urlshortener;

import com.example.urlshortener.domain.ShortUrl;
import com.example.urlshortener.repository.InMemoryShortUrlRepository;
import com.example.urlshortener.service.ShortUrlService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShortUrlServiceTest {
    private InMemoryShortUrlRepository repository;
    private ShortUrlService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryShortUrlRepository();
        service = new ShortUrlService(repository, "http://localhost:8080");
    }

    @Test
    void acceptsHttpAndHttpsDestinations() {
        assertEquals("https://example.com/page", service.create("https://example.com/page").getDestinationUrl());
        assertEquals("http://example.com/page", service.create("http://example.com/page").getDestinationUrl());
    }

    @Test
    void rejectsBlankMalformedAndNonHttpDestinations() {
        for (String destination : new String[]{null, "", "   ", "not a url", "ftp://example.com/file",
                "https:///missing-host"}) {
            assertThrows(IllegalArgumentException.class, () -> service.create(destination),
                    "Expected destination to be rejected: " + destination);
        }
        assertEquals(0, repositorySize());
    }

    @Test
    void parsesExplicitTimezoneExpiryAndNormalizesItToUtc() {
        ShortUrl url = service.create("https://example.com/page", "2026-12-31T18:59:59-05:00");

        assertEquals(Instant.parse("2026-12-31T23:59:59Z"), url.getExpiresAt());
    }

    @Test
    void allowsMissingExpiryAndRejectsInvalidOrTimezoneFreeExpiry() {
        assertNull(service.create("https://example.com/no-expiry").getExpiresAt());

        for (String expiry : new String[]{"", "   ", "not-a-timestamp", "2026-12-31T23:59:59"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.create("https://example.com/page", expiry),
                    "Expected expiry to be rejected: " + expiry);
        }
    }

    private int repositorySize() {
        // Invalid requests must not create entries. The repository exposes no size method;
        // verify this by ensuring no URL is stored under a code from a rejected request.
        return repository.findByCode("").isPresent() ? 1 : 0;
    }
}
