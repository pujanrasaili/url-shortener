package com.pujan.urlshortener.controller;

import com.pujan.urlshortener.dto.UrlRequest;
import com.pujan.urlshortener.dto.UrlResponse;
import com.pujan.urlshortener.model.UrlMapping;
import com.pujan.urlshortener.service.UrlShortenerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.NoSuchElementException;

@RestController
public class UrlController {

    private final UrlShortenerService service;

    public UrlController(UrlShortenerService service) {
        this.service = service;
    }

    @PostMapping("/api/shorten")
    public ResponseEntity<UrlResponse> shorten(@Valid @RequestBody UrlRequest request) {
        UrlMapping mapping = service.shorten(request.getLongUrl());
        UrlResponse response = new UrlResponse(
                service.buildShortUrl(mapping.getShortCode()),
                mapping.getLongUrl(),
                mapping.getClickCount()
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{shortCode:[a-zA-Z0-9]+}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
        UrlMapping mapping = service.resolve(shortCode);
        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(URI.create(mapping.getLongUrl()));
        return new ResponseEntity<>(headers, HttpStatus.FOUND); // 302 redirect
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage());
    }
}
