package com.pujan.urlshortener.service;

import com.pujan.urlshortener.model.UrlMapping;
import com.pujan.urlshortener.repository.UrlMappingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:url_creation_tests",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false",
        "spring.jpa.show-sql=false"
})
class UrlCreationTest {

    @Autowired
    private UrlShortenerService service;

    @Autowired
    private UrlMappingRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void resetDatabase() {
        repository.deleteAll();
    }

    @Test
    void storesFinalBase62Code() {
        UrlMapping mapping = service.shorten(
                "https://example.com/article"
        );

        UrlMapping stored = repository.findById(mapping.getId())
                .orElseThrow();

        assertEquals(Base62Encoder.encode(stored.getId()),
                stored.getShortCode());

        assertFalse(stored.getShortCode().startsWith("_"));
    }

    @Test
    void createsDistinctUrlsConcurrently() throws Exception {
        int requests = 12;

        ExecutorService executor = Executors.newFixedThreadPool(6);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<UrlMapping>> futures = new ArrayList<>();

            for (int i = 0; i < requests; i++) {
                String url = "https://example.com/concurrent/" + i;

                futures.add(executor.submit(() -> {
                    start.await();
                    return service.shorten(url);
                }));
            }

            start.countDown();

            Set<String> codes = new HashSet<>();

            for (Future<UrlMapping> future : futures) {
                UrlMapping mapping = future.get(20, TimeUnit.SECONDS);

                assertTrue(codes.add(mapping.getShortCode()));

                assertEquals(Base62Encoder.encode(mapping.getId()),
                        mapping.getShortCode());
            }

            assertEquals(requests, codes.size());
            assertEquals(requests, repository.count());

        } finally {
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void rollsBackWhenFinalCodeCannotBeSaved() {
        jdbc.execute("""
                ALTER TABLE url_mapping
                ADD CONSTRAINT test_final_code_failure
                CHECK (
                    long_url <> 'https://example.com/rollback'
                    OR SUBSTRING(short_code, 1, 1) = '_'
                )
                """);

        try {
            assertThrows(DataIntegrityViolationException.class,
                    () -> service.shorten(
                            "https://example.com/rollback"
                    ));

            assertEquals(0, repository.count());

        } finally {
            jdbc.execute("""
                    ALTER TABLE url_mapping
                    DROP CONSTRAINT test_final_code_failure
                    """);
        }
    }
}
