# URL Shortener

[![Java CI](https://github.com/pujanrasaili/url-shortener/actions/workflows/java-ci.yml/badge.svg)](https://github.com/pujanrasaili/url-shortener/actions/workflows/java-ci.yml)

A URL shortening application built with Spring Boot, Spring Data JPA and H2.

## Features

- Shorten valid HTTP and HTTPS URLs.
- Redirect short links to their original destinations.
- Base62 short code generation.
- Duplicate URL prevention within a single application instance.
- Atomic redirect click counting.
- Structured REST API error responses.
- Responsive web interface with clipboard functionality.

## Tech Stack

- Java 17+
- Spring Boot 4.2.1
- Spring Data JPA and Hibernate
- H2 Database
- Maven
- HTML, CSS and JavaScript
- JUnit and Spring Boot Test
- GitHub Actions

## Getting Started

Prerequisites: JDK 17 or later and Maven.

    git clone https://github.com/pujanrasaili/url-shortener.git
    cd url-shortener
    mvn spring-boot:run

Open http://localhost:8080 in your browser.

## Build and Run

    mvn clean verify
    java -jar target/url-shortener-1.0.0.jar

## API Reference

### Shorten a URL

    POST /api/shorten
    Content-Type: application/json

Request:

    {
      "longUrl": "https://example.com/products/example"
    }

Example response:

    {
      "shortUrl": "http://localhost:8080/1",
      "longUrl": "https://example.com/products/example",
      "clickCount": 0
    }

### Redirect

    GET /{shortCode}

Returns an HTTP 302 redirect and increments the click counter.

## Architecture

- Controller: HTTP endpoints.
- DTO: Request and response objects.
- Service: Business logic.
- Repository: Database access.
- Model: JPA database entity.

## Testing

    mvn clean verify

The project includes 74 automated tests covering URL validation,
Base62 encoding, REST endpoints, concurrent requests,
transaction rollback and application configuration.

GitHub Actions automates builds and tests on Windows and Linux
using Java 17 and Java 25.

## Limitations

- In-memory database records are lost after restart.
- Duplicate prevention is designed for a single application instance.
- Short codes are predictable.
- Click counts represent requests, not unique visitors.
- URL validation does not guarantee destination safety.
- Authentication and rate limiting are not implemented.

Designed for local development and demonstration, not unrestricted
public deployment.

## Release History

See [CHANGELOG.md](CHANGELOG.md).

## Author

Pujan Rasaili

GitHub: https://github.com/pujanrasaili
