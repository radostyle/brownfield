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

Create a short URL with `POST /api/urls` and JSON body `{"destinationUrl":"https://example.com/page"}`. The response contains `code`, `destinationUrl`, and `shortUrl`. `GET /{code}` redirects and increments the click count. Query click stats through `GET /api/urls/{code}/stats`.

Storage is in memory and resets when the application restarts.
