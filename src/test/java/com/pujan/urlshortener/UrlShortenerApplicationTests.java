package com.pujan.urlshortener;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:url_context_tests",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class UrlShortenerApplicationTests {

    @Autowired
    private Environment environment;

    @Test
    void contextLoads() {
    }

    @Test
    void databaseConsoleDisabledByDefault() {
        assertEquals("false",
                environment.getProperty("spring.h2.console.enabled"));
    }

    @Test
    void serverBindsToLoopbackByDefault() {
        assertEquals("127.0.0.1",
                environment.getProperty("server.address"));
    }

    @Test
    void openInViewDisabledByDefault() {
        assertEquals("false",
                environment.getProperty("spring.jpa.open-in-view"));
    }

    @Test
    void defaultErrorsExcludeInternalDetails() {
        assertEquals("never",
                environment.getProperty("server.error.include-stacktrace"));

        assertEquals("never",
                environment.getProperty("server.error.include-message"));

        assertEquals("never",
                environment.getProperty("server.error.include-binding-errors"));

        assertEquals("false",
                environment.getProperty("server.error.include-exception"));
    }
}
