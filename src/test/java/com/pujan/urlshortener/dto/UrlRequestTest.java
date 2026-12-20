package com.pujan.urlshortener.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class UrlRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setup() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cleanup() {
        factory.close();
    }

    private boolean isValid(String url) {
        UrlRequest request = new UrlRequest();
        request.setLongUrl(url);
        return validator.validate(request).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://example.com",
            "http://example.com",
            "https://example.com/path",
            "https://example.com?search=test",
            "https://example.com#section",
            "https://example.com:8443/path",
            "https://example.com/path?q=hello%20world",
            "https://example.com:65535",
            "HTTPS://example.com",
            "http://[::1]:8080/path"
    })
    void acceptsValidUrls(String url) {
        assertTrue(isValid(url));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "example.com",
            "/relative/path",
            "ftp://example.com",
            "javascript:alert(1)",
            "https:///path",
            "https://",
            "https://bad_host",
            "https://example.com/invalid path",
            "https://example.com/%ZZ",
            "https://user:password@example.com",
            "https://example.com:65536",
            "https://example.com:0",
            "https://example.com:",
            " https://example.com",
            "https://example.com "
    })
    void rejectsInvalidUrls(String url) {
        assertFalse(isValid(url));
    }

    @Test
    void acceptsMaximumLengthUrl() {
        String prefix = "https://example.com/";
        String url = prefix + "a".repeat(2048 - prefix.length());

        assertEquals(2048, url.length());
        assertTrue(isValid(url));
    }

    @Test
    void rejectsOversizedUrl() {
        String prefix = "https://example.com/";
        String url = prefix + "a".repeat(2049 - prefix.length());

        assertEquals(2049, url.length());
        assertFalse(isValid(url));
    }
}
