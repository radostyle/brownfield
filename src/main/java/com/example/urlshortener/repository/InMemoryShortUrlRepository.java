package com.example.urlshortener.repository;

import com.example.urlshortener.domain.ShortUrl;
import org.springframework.stereotype.Repository;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Thread-safe, in-memory URL store. */
@Repository
public class InMemoryShortUrlRepository {
    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int CODE_LENGTH = 6;
    private final ConcurrentMap<String, ShortUrl> urls = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public ShortUrl save(String destinationUrl) {
        return save(destinationUrl, null);
    }

    public ShortUrl save(String destinationUrl, Instant expiresAt) {
        while (true) {
            String code = newCode();
            ShortUrl url = new ShortUrl(code, destinationUrl, expiresAt);
            if (urls.putIfAbsent(code, url) == null) {
                return url;
            }
        }
    }

    public Optional<ShortUrl> findByCode(String code) {
        return Optional.ofNullable(urls.get(code));
    }

    /**
     * Resolves a URL and records a click only if it has not expired at {@code now}.
     * Unknown codes and expired URLs are represented by distinct outcomes.
     */
    public RedirectResult recordClick(String code, Instant now) {
        Objects.requireNonNull(now, "now");
        ShortUrl url = urls.get(code);
        if (url == null) {
            return RedirectResult.unknown();
        }
        if (url.getExpiresAt() != null && !url.getExpiresAt().isAfter(now)) {
            return RedirectResult.expired(url);
        }
        url.recordClick();
        return RedirectResult.redirected(url);
    }

    /** Compatibility overload for callers that do not supply a time. */
    public Optional<ShortUrl> recordClick(String code) {
        RedirectResult result = recordClick(code, Instant.now());
        return result.status() == RedirectStatus.REDIRECTED
                ? Optional.of(result.url())
                : Optional.empty();
    }

    private String newCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    public enum RedirectStatus {
        REDIRECTED,
        EXPIRED,
        UNKNOWN
    }

    public record RedirectResult(RedirectStatus status, ShortUrl url) {
        public RedirectResult {
            Objects.requireNonNull(status, "status");
            if (status != RedirectStatus.UNKNOWN) {
                Objects.requireNonNull(url, "url");
            }
        }

        private static RedirectResult redirected(ShortUrl url) {
            return new RedirectResult(RedirectStatus.REDIRECTED, url);
        }

        private static RedirectResult expired(ShortUrl url) {
            return new RedirectResult(RedirectStatus.EXPIRED, url);
        }

        private static RedirectResult unknown() {
            return new RedirectResult(RedirectStatus.UNKNOWN, null);
        }
    }
}
