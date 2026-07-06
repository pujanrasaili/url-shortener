# URL Shortener

A simple URL shortener REST API built with **Spring Boot**, **Spring Data JPA**, and **H2/MySQL**.
Paste in a long URL, get back a short one. Visiting the short URL redirects you to the original.

Built as a learning project to practice Spring Boot's layered architecture (Controller → Service → Repository), JPA/ORM, and REST API design.

## Screenshot

<img width="1897" height="1025" alt="image" src="https://github.com/user-attachments/assets/4c3bc646-0d45-44ca-9a61-fcb4364ec66f" />

## Features

- Shorten any valid `http(s)` URL
- Redirects short URL → original URL
- Returns the existing short code if a URL was already shortened before (no duplicates)
- Tracks click count per short URL
- Simple web UI to test it in the browser
- Swappable database: H2 (in-memory, zero setup) for development, MySQL for production

## Tech Stack

- Java 17
- Spring Boot 3
- Spring Data JPA / Hibernate
- H2 (dev) / MySQL (prod)
- Maven
- Lombok

## Project Structure

```
src/main/java/com/pujan/urlshortener/
├── model/          # UrlMapping JPA entity
├── repository/     # Spring Data JPA repository
├── service/        # Business logic + Base62 short-code generator
├── controller/      # REST endpoints
└── dto/             # Request/response objects
```

## Getting Started

### Prerequisites
- Java 17+
- Maven (or use the included `mvnw` wrapper, if you add one)

### Run locally (H2, default — no setup needed)

```bash
git clone https://github.com/pujanrasaili/url-shortener.git
cd url-shortener
mvn spring-boot:run
```

The app starts at `http://localhost:8080`. Open that URL in your browser to use the simple UI,
or use the API directly (see below).

H2 console (to inspect the DB while it runs): `http://localhost:8080/h2-console`
JDBC URL: `jdbc:h2:mem:urldb`, user: `sa`, no password.

### Switching to MySQL

1. Create a database: `CREATE DATABASE urlshortener;`
2. In `src/main/resources/application.properties`, comment out the H2 lines and uncomment the MySQL lines
3. Update the MySQL username/password to match your local setup
4. Run again with `mvn spring-boot:run`

## API Reference

### Shorten a URL

```
POST /api/shorten
Content-Type: application/json

{
  "longUrl": "https://example.com/some/very/long/path"
}
```

**Response**
```json
{
  "shortUrl": "http://localhost:8080/1B",
  "longUrl": "https://example.com/some/very/long/path",
  "clickCount": 0
}
```

### Visit a short URL

```
GET /{shortCode}
```

Responds with a `302` redirect to the original long URL, and increments its click count.

## Example with curl

```bash
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"longUrl": "https://github.com/pujanrasaili"}'
```

## Future Improvements

- [ ] Custom aliases (choose your own short code)
- [ ] Link expiry dates
- [ ] QR code generation per short link
- [ ] Basic analytics dashboard (clicks over time)
- [ ] Rate limiting
- [ ] User accounts to manage your own links

## Author

**Pujan Rasaili** — Software Engineering student
GitHub: [@pujanrasaili](https://github.com/pujanrasaili)
