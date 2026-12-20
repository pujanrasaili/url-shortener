package com.pujan.urlshortener.service;

import com.pujan.urlshortener.model.UrlMapping;
import com.pujan.urlshortener.repository.UrlMappingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.Objects;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Service
public class UrlShortenerService {

    private final UrlMappingRepository repository;
    private final TransactionTemplate creationTransaction;
    private final Object[] creationLocks = new Object[64];

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public UrlShortenerService(
            UrlMappingRepository repository,
            PlatformTransactionManager transactionManager) {
        this.repository = repository;

        creationTransaction = new TransactionTemplate(transactionManager);
        creationTransaction.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        Arrays.setAll(creationLocks, index -> new Object());
    }

    public UrlMapping shorten(String longUrl) {
        Objects.requireNonNull(longUrl, "URL must not be null");

        int index = Math.floorMod(longUrl.hashCode(), creationLocks.length);

        synchronized (creationLocks[index]) {
            return Objects.requireNonNull(
                    creationTransaction.execute(status -> createOrReuse(longUrl))
            );
        }
    }

    private UrlMapping createOrReuse(String longUrl) {
        // If this long URL was already shortened before, just return the existing mapping.
        Optional<UrlMapping> existing = repository.findByLongUrl(longUrl);
        if (existing.isPresent()) {
            return existing.get();
        }

        // Save first (without short code) so we get an auto-generated id from the DB,
        // then Base62-encode that id into the short code and save again.
        UrlMapping mapping = new UrlMapping();
        mapping.setLongUrl(longUrl);
        mapping.setShortCode("_" + UUID.randomUUID().toString()
                .replace("-", "").substring(0, 19));
        UrlMapping saved = repository.save(mapping);

        String shortCode = Base62Encoder.encode(saved.getId());
        saved.setShortCode(shortCode);
        return repository.save(saved);
    }

    @Transactional
    public UrlMapping resolve(String shortCode) {
        int updated = repository.incrementClickCount(shortCode);

        if (updated == 0) {
            throw new NoSuchElementException(
                    "No URL found for code: " + shortCode);
        }

        return repository.findByShortCode(shortCode)
                .orElseThrow(() -> new NoSuchElementException(
                        "No URL found for code: " + shortCode));
    }

    public String buildShortUrl(String shortCode) {
        return baseUrl + "/" + shortCode;
    }
}
