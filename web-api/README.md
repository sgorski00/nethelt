# NetHelt Web API

Spring Boot REST API for the NetHelt project. 

## Features

- Authentication and authorization (JWT)
- OAuth2 providers support: register/login/link accounts
- Multi-channel Notifications
- Networks, devices and desktop agent management
- Monitoring tasks, results and metrics
- Device discovery in the local network
- Alert rules and AI anomaly detection
- Admin panel API: users, user statistics, error logs, scheduled jobs

## Tech Stack

- Java 25
- Spring Boot 4
- Spring Security
- Spring Data JPA
- PostgreSQL
- Maven

## Building

Build the module together with required dependencies:
```bash
mvn clean install -pl web-api -am
```

## Running

### Using Docker (recommended)

See [infrastructure/README.md](../infrastructure/README.md).

### Manual

Build the application first:
```bash
mvn clean install -pl web-api -am
```

Run:
```bash
java -jar target/web-api-1.0-SNAPSHOT.jar
```

The API runs on port 8080 by default.
