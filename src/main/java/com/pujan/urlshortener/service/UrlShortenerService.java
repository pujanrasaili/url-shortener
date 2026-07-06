package com.pujan.urlshortener.service;

import com.pujan.urlshortener.model.UrlMapping;
import com.pujan.urlshortener.repository.UrlMappingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class UrlShortenerService {

    private final UrlMappingRepository repository;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public UrlShortenerService(UrlMappingRepository repository) {
        this.repository = repository;
    }

    public UrlMapping shorten(String longUrl) {
        // If this long URL was already shortened before, just return the existing mapping.
        Optional<UrlMapping> existing = repository.findByLongUrl(longUrl);
        if (existing.isPresent()) {
            return existing.get();
        }

        // Save first (without short code) so we get an auto-generated id from the DB,
        // then Base62-encode that id into the short code and save again.
        UrlMapping mapping = new UrlMapping();
        mapping.setLongUrl(longUrl);
        mapping.setShortCode("TEMP"); // placeholder to satisfy the not-null/unique constraint
        UrlMapping saved = repository.save(mapping);

        String shortCode = Base62Encoder.encode(saved.getId());
        saved.setShortCode(shortCode);
        return repository.save(saved);
    }

    public UrlMapping resolve(String shortCode) {
        UrlMapping mapping = repository.findByShortCode(shortCode)
                .orElseThrow(() -> new NoSuchElementException("No URL found for code: " + shortCode));

        mapping.setClickCount(mapping.getClickCount() + 1);
        return repository.save(mapping);
    }

    public String buildShortUrl(String shortCode) {
        return baseUrl + "/" + shortCode;
    }
}
