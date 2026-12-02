# Setup

## Requirements

Install Java 17 and Maven. Run the commands below from the project root.

## Build

```sh
mvn package
```

## Test

```sh
mvn test
```

## Run

```sh
mvn spring-boot:run
```

The application listens on port 8080 by default. Set `SERVER_PORT` to choose another port, for example:

```sh
SERVER_PORT=9090 mvn spring-boot:run
```

Storage is in memory and is not persisted between application runs. The API document is [`openapi.yaml`](openapi.yaml) in the project root.