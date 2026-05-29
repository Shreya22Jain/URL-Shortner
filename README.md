# Distributed URL Shortener

High-throughput URL shortening platform built with **Spring Boot 3.4**, **MySQL sharding**, **Redis**, **Kafka**, and **Docker**.

## Architecture

Three microservices:

| Service | Port | Responsibility |
|---------|------|----------------|
| **api-service** | 8081 | Create URLs, metadata, stats |
| **redirect-service** | 8082 | 302 redirects (hot path) |
| **analytics-service** | 8083 | Async click ingestion & stats |

Shared **common** library: sharding, Base62/Snowflake IDs, Kafka events, Redis token-bucket rate limiter.

## Prerequisites

- **Java 21** and **Maven 3.9+**
- Either **Docker Desktop** (simplest), **or** MySQL + Redis + Kafka via Homebrew

> If you see `command not found: docker`, see **[LOCAL_SETUP.md](LOCAL_SETUP.md)** for install steps and a no-Docker workflow.

## Quick start (Docker)

Requires [Docker Desktop](https://www.docker.com/products/docker-desktop/) running (or `brew install docker-compose`).

```bash
docker compose up --build
# If that fails, use: docker-compose up --build
```

Create a short URL:

```bash
curl -s -X POST http://localhost:8081/api/v1/urls \
  -H 'Content-Type: application/json' \
  -d '{"longUrl":"https://example.com/docs"}' | jq
```

Follow the redirect (replace `CODE`):

```bash
curl -I http://localhost:8082/CODE
```

View click stats:

```bash
curl -s http://localhost:8081/api/v1/urls/CODE/stats | jq
```

## Local development without Docker

Install and start MySQL, Redis, Kafka with Homebrew, then run all services with the **`local`** profile:

```bash
brew install mysql redis kafka
brew services start mysql redis kafka
mysql -u root -e "CREATE DATABASE IF NOT EXISTS urlshortener;"

mvn -pl api-service spring-boot:run -Dspring-boot.run.profiles=local
mvn -pl redirect-service spring-boot:run -Dspring-boot.run.profiles=local
mvn -pl analytics-service spring-boot:run -Dspring-boot.run.profiles=local
```

Full details: **[LOCAL_SETUP.md](LOCAL_SETUP.md)**

```bash
chmod +x scripts/demo.sh && ./scripts/demo.sh
```

## Local development (Docker infra only)

```bash
docker compose up mysql-shard-0 mysql-shard-1 redis kafka -d
mvn -pl api-service spring-boot:run
mvn -pl redirect-service spring-boot:run
mvn -pl analytics-service spring-boot:run
```

## Key features

- **Multi-level cache** (redirect): Caffeine L1 → Redis L2 → MySQL L3
- **Consistent-hash sharding** across 2 MySQL shards
- **Async analytics** via Kafka (`click-events` topic) — zero impact on redirect latency
- **Token-bucket rate limiting** (Redis Lua) on API writes and redirects
- **Prometheus metrics** at `/actuator/prometheus`

## Load testing

After creating a URL, run k6 (requires [k6](https://k6.io/) installed):

```bash
SHORT_CODE=yourCode k6 run load-tests/redirect-load.js
```

## Project structure

```
common/              Shared models, sharding, rate limiter, migrations
api-service/         URL creation API
redirect-service/    Redirect + cache + Kafka producer
analytics-service/   Kafka consumer + stats API
load-tests/          k6 scripts
docker-compose.yml   Full stack orchestration
```

See [DOCUMENTATION.md](DOCUMENTATION.md) for detailed design and API reference.

## Build

```bash
mvn clean install
```
