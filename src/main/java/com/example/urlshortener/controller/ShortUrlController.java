package com.example.urlshortener.controller;

import com.example.urlshortener.domain.ShortUrl;
import com.example.urlshortener.repository.InMemoryShortUrlRepository;
import com.example.urlshortener.service.ShortUrlService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ShortUrlController {
    private final ShortUrlService service;
    private final InMemoryShortUrlRepository repository;

    public ShortUrlController(ShortUrlService service, InMemoryShortUrlRepository repository) {
        this.service = service;
        this.repository = repository;
    }

    @PostMapping("/api/urls")
    public ResponseEntity<CreateUrlResponse> create(@RequestBody(required = false) CreateUrlRequest request) {
        try {
            ShortUrl url = service.create(request == null ? null : request.destinationUrl());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new CreateUrlResponse(url.getCode(), url.getDestinationUrl(), service.getShortUrl(url)));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    @GetMapping("/api/urls/{code}/stats")
    public ClickStatsResponse stats(@PathVariable String code) {
        ShortUrl url = repository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown short code"));
        return new ClickStatsResponse(url.getCode(), url.getDestinationUrl(), url.getClickCount());
    }

    @GetMapping("/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        ShortUrl url = repository.recordClick(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown short code"));
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, url.getDestinationUrl())
                .build();
    }

    public record CreateUrlRequest(String destinationUrl) { }
    public record CreateUrlResponse(String code, String destinationUrl, String shortUrl) { }
    public record ClickStatsResponse(String code, String destinationUrl, long clickCount) { }
}
