package com.example.urlshortener.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/** A short URL with an atomic in-memory click count. */
public final class ShortUrl {
    private final String code;
    private final String destinationUrl;
    private final Instant expiresAt;
    private final AtomicLong clickCount = new AtomicLong();

    /** Creates a non-expiring short URL. */
    public ShortUrl(String code, String destinationUrl) {
        this(code, destinationUrl, null);
    }

    public ShortUrl(String code, String destinationUrl, Instant expiresAt) {
        this.code = Objects.requireNonNull(code, "code");
        this.destinationUrl = Objects.requireNonNull(destinationUrl, "destinationUrl");
        this.expiresAt = expiresAt;
    }

    public String getCode() { return code; }
    public String getDestinationUrl() { return destinationUrl; }
    public Instant getExpiresAt() { return expiresAt; }
    public long getClickCount() { return clickCount.get(); }
    public long recordClick() { return clickCount.incrementAndGet(); }
}
