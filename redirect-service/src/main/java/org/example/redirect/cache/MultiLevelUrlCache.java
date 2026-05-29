package org.example.redirect.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.micrometer.core.instrument.MeterRegistry;
import org.example.common.model.UrlCacheEntry;
import org.example.common.model.UrlMapping;
import org.example.common.repository.UrlMappingRepository;
import org.example.common.sharding.ShardContext;
import org.example.common.sharding.ShardRouter;
import org.example.redirect.config.CacheProperties;
import org.example.redirect.metrics.RedirectMetrics;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class MultiLevelUrlCache {

    private static final String CACHE_KEY_PREFIX = "url:";

    private final Cache<String, UrlCacheEntry> l1Cache;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final UrlMappingRepository repository;
    private final ShardRouter shardRouter;
    private final Duration l2Ttl;
    private final RedirectMetrics redirectMetrics;

    public MultiLevelUrlCache(
            CacheProperties cacheProperties,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            UrlMappingRepository repository,
            ShardRouter shardRouter,
            MeterRegistry meterRegistry,
            RedirectMetrics redirectMetrics) {
        this.redirectMetrics = redirectMetrics;
        this.l1Cache = Caffeine.newBuilder()
                .maximumSize(cacheProperties.getL1().getMaxSize())
                .expireAfterWrite(cacheProperties.getL1().getTtlSeconds(), TimeUnit.SECONDS)
                .recordStats()
                .build();
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.repository = repository;
        this.shardRouter = shardRouter;
        this.l2Ttl = Duration.ofHours(cacheProperties.getL2().getTtlHours());

        meterRegistry.gauge("cache.l1.size", l1Cache, Cache::estimatedSize);
        meterRegistry.gauge("cache.l1.hit.ratio", l1Cache, c -> c.stats().hitRate());
    }

    public Optional<UrlCacheEntry> get(String shortCode) {
        UrlCacheEntry l1Hit = l1Cache.getIfPresent(shortCode);
        if (l1Hit != null) {
            redirectMetrics.recordL1Hit();
            return Optional.of(l1Hit);
        }

        String redisKey = CACHE_KEY_PREFIX + shortCode;
        String json = redisTemplate.opsForValue().get(redisKey);
        if (json != null) {
            try {
                UrlCacheEntry entry = objectMapper.readValue(json, UrlCacheEntry.class);
                l1Cache.put(shortCode, entry);
                return Optional.of(entry);
            } catch (JsonProcessingException e) {
                redisTemplate.delete(redisKey);
            }
        }

        Optional<UrlMapping> dbResult = loadFromDatabase(shortCode);
        if (dbResult.isEmpty()) {
            redirectMetrics.recordCacheMiss();
            return Optional.empty();
        }
        redirectMetrics.recordCacheMiss();

        UrlMapping mapping = dbResult.get();
        UrlCacheEntry entry = new UrlCacheEntry(mapping.getLongUrl(), mapping.getExpiresAt());
        put(shortCode, entry);
        return Optional.of(entry);
    }

    public void put(String shortCode, UrlCacheEntry entry) {
        l1Cache.put(shortCode, entry);
        try {
            String json = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForValue().set(CACHE_KEY_PREFIX + shortCode, json, l2Ttl);
        } catch (JsonProcessingException ignored) {
            // L1 still populated; L2 write failure is non-fatal
        }
    }

    private Optional<UrlMapping> loadFromDatabase(String shortCode) {
        try {
            ShardContext.setShard(shardRouter.resolveShard(shortCode));
            return repository.findByShortCode(shortCode);
        } finally {
            ShardContext.clear();
        }
    }

    public Optional<UrlCacheEntry> resolve(String shortCode) {
        Optional<UrlCacheEntry> entry = get(shortCode);
        if (entry.isEmpty()) {
            return Optional.empty();
        }
        if (entry.get().isExpired(Instant.now())) {
            invalidate(shortCode);
            return Optional.empty();
        }
        return entry;
    }

    public void invalidate(String shortCode) {
        l1Cache.invalidate(shortCode);
        redisTemplate.delete(CACHE_KEY_PREFIX + shortCode);
    }
}
