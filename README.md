# Spring Boot URL Shortener

Requires Java 17 and Maven.

Start the app from the project root:

```sh
mvn spring-boot:run
```

It listens on port 8080 by default; set `SERVER_PORT` to override it, for example `SERVER_PORT=9090 mvn spring-boot:run`.

Run the JUnit suite with:

```sh
mvn test
```

Create a short URL with `POST /api/urls` and JSON body `{"destinationUrl":"https://example.com/page"}`. The optional `expiresAt` field accepts an ISO-8601 timestamp with an explicit timezone, for example `{"destinationUrl":"https://example.com/page","expiresAt":"2026-12-31T23:59:59Z"}`. The response contains `code`, `destinationUrl`, `shortUrl`, and `expiresAt`; expiry is returned normalized to UTC, or `null` when the link does not expire. Invalid or timezone-free expiry values return HTTP 400.

`GET /{code}` redirects and increments the click count for an unexpired link. Expired links return HTTP 410 Gone and do not increment the count; unknown codes return HTTP 404. Query click stats, including `expiresAt`, through `GET /api/urls/{code}/stats`.

Storage is in memory and resets when the application restarts.
