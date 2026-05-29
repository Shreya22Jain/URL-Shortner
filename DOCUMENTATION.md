# Distributed URL Shortener — Architecture & API Guide

## 1. Overview

This system shortens URLs and serves redirects at high throughput using a **microservices** layout:

- **api-service** — writes and admin reads
- **redirect-service** — read-heavy redirect path with caching
- **analytics-service** — decoupled click tracking via Kafka

Infrastructure: **2× MySQL shards**, **Redis**, **Kafka (KRaft)**.

## 2. Request flows

### Create URL

```
Client → POST /api/v1/urls → api-service
  → Snowflake ID + Base62 short code
  → ShardRouter picks MySQL shard
  → INSERT url_mappings
  → Invalidate Redis cache key
  → 201 Created
```

### Redirect (hot path)

```
Client → GET /{code} → redirect-service
  → Token-bucket rate limit (Redis)
  → L1 Caffeine → L2 Redis → L3 MySQL shard
  → Async Kafka publish (click-events)
  → 302 Found
```

### Analytics

```
Kafka click-events → analytics-service (batch consumer)
  → INSERT click_events (MySQL shard 0)
api-service GET /stats → HTTP → analytics-service /internal/stats/{code}
```

## 3. Data model

### `url_mappings` (each shard)

| Column | Description |
|--------|-------------|
| `id` | Snowflake primary key |
| `short_code` | Base62 code (unique, indexed) |
| `long_url` | Target URL |
| `created_at` | Creation time |
| `expires_at` | Optional TTL |
| `owner_id` | Optional owner |

### `click_events` (analytics DB on shard 0)

| Column | Description |
|--------|-------------|
| `short_code` | Indexed |
| `clicked_at` | Event time |
| `client_ip`, `user_agent`, `referrer` | Request metadata |

## 4. Sharding

`ShardRouter` uses **CRC32** consistent hashing:

```
shardIndex = floorMod(crc32(shortCode), shardCount)
```

The same `short_code` always routes to the same shard for reads and writes.

## 5. Caching strategy

| Level | Technology | TTL | Purpose |
|-------|------------|-----|---------|
| L1 | Caffeine (in-process) | 60s | Sub-ms hits |
| L2 | Redis JSON | 24h | Shared across redirect replicas |
| L3 | MySQL | — | Source of truth |

On create, api-service deletes `url:{code}` in Redis (cache-aside invalidation).

## 6. Rate limiting

`TokenBucketRateLimiter` runs an atomic **Redis Lua** script per client key:

- **api-service**: `ratelimit:api:{ip}` — ~10 creates/min (configurable)
- **redirect-service**: `ratelimit:redirect:{ip}` — 100/s refill, burst 200

Returns **429** with `Retry-After` when exhausted.

## 7. API reference

### api-service (8081)

**POST /api/v1/urls**

```json
{
  "longUrl": "https://example.com",
  "customAlias": null,
  "ttlDays": 30
}
```

Response `201`:

```json
{
  "shortCode": "a1B2c3",
  "shortUrl": "http://localhost:8082/a1B2c3",
  "longUrl": "https://example.com",
  "createdAt": "2026-05-30T12:00:00Z",
  "expiresAt": null
}
```

**GET /api/v1/urls/{code}** — metadata

**GET /api/v1/urls/{code}/stats** — click count + recent events

### redirect-service (8082)

**GET /{code}** — `302` redirect, `404` not found, `410` expired, `429` rate limited

### analytics-service (8083)

**GET /internal/stats/{code}** — internal stats (used by api-service)

## 8. Observability

| Endpoint | Service |
|----------|---------|
| `/actuator/health` | All |
| `/actuator/prometheus` | All |

Redirect metrics:

- `redirect.requests.total`
- `redirect.cache.l1.hits`
- `redirect.cache.miss`
- `redirect.ratelimit.rejected`
- `redirect.latency` (timer)
- `cache.l1.hit.ratio` (gauge)

## 9. Configuration

Key properties in each service `application.yml`:

| Property | Description |
|----------|-------------|
| `sharding.enabled` | Enable multi-datasource routing |
| `sharding.datasources[]` | Per-shard JDBC URLs |
| `flyway.shard-migration-enabled` | Run Flyway on all shards (api, redirect) |
| `cache.l1.*` / `cache.l2.*` | Cache sizing (redirect) |
| `rate-limit.*` | Token bucket capacity/refill |

Docker profile (`SPRING_PROFILES_ACTIVE=docker`) points at Compose service hostnames.

## 10. Design trade-offs

| Decision | Rationale |
|----------|-----------|
| Kafka for clicks | Redirect path never waits on analytics DB |
| 2 shards (start) | Demonstrates sharding; scale N via config |
| CRC32 routing | Simple, stable; production may use full hash ring |
| Analytics on shard 0 | Single DB for aggregates; URLs remain sharded |
| Snowflake + Base62 | No collision checks on hot path |

## 11. Scaling notes

- **Horizontal scale**: Run multiple `redirect-service` replicas behind a load balancer; Redis L2 + rate limiter coordinate across instances.
- **10k+ RPS**: Requires cache hit ratio >95%, sufficient redirect replicas, and load testing (see `load-tests/redirect-load.js`).
- **Kafka**: Increase `click-events` partitions for higher click throughput.
