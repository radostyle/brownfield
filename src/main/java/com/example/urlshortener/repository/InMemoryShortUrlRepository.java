package com.example.urlshortener.repository;

import com.example.urlshortener.domain.ShortUrl;
import org.springframework.stereotype.Repository;

import java.security.SecureRandom;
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
        while (true) {
            String code = newCode();
            ShortUrl url = new ShortUrl(code, destinationUrl);
            if (urls.putIfAbsent(code, url) == null) {
                return url;
            }
        }
    }

    public Optional<ShortUrl> findByCode(String code) {
        return Optional.ofNullable(urls.get(code));
    }

    /** Atomically resolves an existing URL and records its redirect click. */
    public Optional<ShortUrl> recordClick(String code) {
        ShortUrl url = urls.get(code);
        if (url == null) {
            return Optional.empty();
        }
        url.recordClick();
        return Optional.of(url);
    }

    private String newCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
