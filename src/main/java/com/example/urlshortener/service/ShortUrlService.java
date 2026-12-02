package com.example.urlshortener.service;

import com.example.urlshortener.domain.ShortUrl;
import com.example.urlshortener.repository.InMemoryShortUrlRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

@Service
public class ShortUrlService {
    private final InMemoryShortUrlRepository repository;
    private final String baseAddress;

    public ShortUrlService(InMemoryShortUrlRepository repository,
                           @Value("${app.base-address:http://localhost:8080}") String baseAddress) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.baseAddress = normalizeBaseAddress(baseAddress);
    }

    /** Creates a short URL that does not expire. */
    public ShortUrl create(String destinationUrl) {
        return create(destinationUrl, null);
    }

    /** Creates a short URL with an optional ISO-8601 expiry containing an explicit offset. */
    public ShortUrl create(String destinationUrl, String expiresAt) {
        String validatedDestination = validateDestinationUrl(destinationUrl);
        Instant expiry = parseExpiry(expiresAt);
        return repository.save(validatedDestination, expiry);
    }

    public String getShortUrl(ShortUrl url) {
        return baseAddress + "/" + url.getCode();
    }

    private static Instant parseExpiry(String value) {
        if (value == null) {
            return null;
        }
        if (value.isBlank()) {
            throw new IllegalArgumentException("Expiry must be an ISO-8601 timestamp with an explicit timezone");
        }
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Expiry must be an ISO-8601 timestamp with an explicit timezone", exception);
        }
    }

    private static String validateDestinationUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Destination URL must not be blank");
        }
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            if (!uri.isAbsolute() || scheme == null
                    || !(scheme.toLowerCase(Locale.ROOT).equals("http")
                    || scheme.toLowerCase(Locale.ROOT).equals("https"))
                    || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalArgumentException("Destination URL must be an absolute HTTP or HTTPS URL");
            }
            return uri.toASCIIString();
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Destination URL is malformed", exception);
        }
    }

    private static String normalizeBaseAddress(String address) {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Application base address must not be blank");
        }
        String result = address.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        if (result.isBlank()) {
            throw new IllegalArgumentException("Application base address must not be blank");
        }
        return result;
    }
}
