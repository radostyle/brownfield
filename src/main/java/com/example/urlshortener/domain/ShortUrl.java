package com.example.urlshortener.domain;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/** A short URL with an atomic in-memory click count. */
public final class ShortUrl {
    private final String code;
    private final String destinationUrl;
    private final AtomicLong clickCount = new AtomicLong();

    public ShortUrl(String code, String destinationUrl) {
        this.code = Objects.requireNonNull(code, "code");
        this.destinationUrl = Objects.requireNonNull(destinationUrl, "destinationUrl");
    }

    public String getCode() { return code; }
    public String getDestinationUrl() { return destinationUrl; }
    public long getClickCount() { return clickCount.get(); }
    public long recordClick() { return clickCount.incrementAndGet(); }
}
