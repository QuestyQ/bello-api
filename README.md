# bello-api

Backend service for **Bello**, a personal operations app for shift workers: rosters across timezones, schedule sharing with family, and household money.

Built as a learning project to apply and test backend design decisions end to end. Each decision is recorded in [`docs/decisions/`](docs/decisions/) with the test or measurement that backs it.

## Stack

Java 25 · Spring Boot 4 · PostgreSQL · Flyway · Spring Security (OAuth2 resource server) · JUnit 5 · Testcontainers · Docker Compose · GitHub Actions

## Run locally

Requires JDK 25 and Docker.

```bash
./mvnw spring-boot:run   # starts Postgres from compose.yaml automatically
./mvnw verify            # unit + integration tests (Testcontainers)
```

## Roadmap

How the work is planned day to day: [docs/ROADMAP.md](docs/ROADMAP.md).

- [ ] Shift API with validation, error handling and JWT auth
- [ ] Offline sync: idempotency keys and optimistic locking
- [ ] Scheduling engine: free windows, collisions, timezone/DST safety
- [ ] Shift-change events: transactional outbox, RabbitMQ, dead-letter queue
- [ ] Calendar feed: Redis caching, ETags, rate limiting
- [ ] Resilient external calendar import
- [ ] OpenAPI contract, web client integration, observability, deployment
- [ ] Analytics pipeline and load testing
