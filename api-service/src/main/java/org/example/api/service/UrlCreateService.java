package org.example.api.service;

import org.example.api.config.UrlShortenerProperties;
import org.example.api.dto.UrlDto;
import org.example.common.encoding.Base62Encoder;
import org.example.common.encoding.SnowflakeIdGenerator;
import org.example.common.model.UrlMapping;
import org.example.common.repository.UrlMappingRepository;
import org.example.common.sharding.ShardContext;
import org.example.common.sharding.ShardRouter;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
public class UrlCreateService {

    private static final String CACHE_KEY_PREFIX = "url:";

    private final UrlMappingRepository repository;
    private final ShardRouter shardRouter;
    private final SnowflakeIdGenerator idGenerator;
    private final StringRedisTemplate redisTemplate;
    private final UrlShortenerProperties properties;
    private final RestClient restClient;

    public UrlCreateService(
            UrlMappingRepository repository,
            ShardRouter shardRouter,
            StringRedisTemplate redisTemplate,
            UrlShortenerProperties properties) {
        this.repository = repository;
        this.shardRouter = shardRouter;
        this.idGenerator = new SnowflakeIdGenerator(1, 1);
        this.redisTemplate = redisTemplate;
        this.properties = properties;
        this.restClient = RestClient.create();
    }

    @Transactional
    public UrlDto.Response create(UrlDto.CreateRequest request) {
        validateUrl(request.longUrl());

        long id = idGenerator.nextId();
        String shortCode = resolveShortCode(request.customAlias(), id);
        int shard = shardRouter.resolveShard(shortCode);

        Instant now = Instant.now();
        Instant expiresAt = request.ttlDays() != null
                ? now.plus(request.ttlDays(), ChronoUnit.DAYS)
                : null;

        UrlMapping mapping = new UrlMapping(
                id,
                shortCode,
                request.longUrl(),
                now,
                expiresAt,
                null
        );

        try {
            ShardContext.setShard(shard);
            if (request.customAlias() != null && repository.existsByShortCode(shortCode)) {
                throw new DuplicateAliasException(shortCode);
            }
            repository.save(mapping);
        } finally {
            ShardContext.clear();
        }

        redisTemplate.delete(CACHE_KEY_PREFIX + shortCode);
        return toResponse(mapping);
    }

    @Transactional(readOnly = true)
    public UrlDto.Response getByCode(String shortCode) {
        UrlMapping mapping = findOnShard(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));
        return toResponse(mapping);
    }

    public UrlDto.StatsResponse getStats(String shortCode) {
        findOnShard(shortCode).orElseThrow(() -> new UrlNotFoundException(shortCode));
        return restClient.get()
                .uri(properties.getAnalyticsServiceUrl() + "/internal/stats/{code}", shortCode)
                .retrieve()
                .body(UrlDto.StatsResponse.class);
    }

    private Optional<UrlMapping> findOnShard(String shortCode) {
        try {
            ShardContext.setShard(shardRouter.resolveShard(shortCode));
            return repository.findByShortCode(shortCode);
        } finally {
            ShardContext.clear();
        }
    }

    private String resolveShortCode(String customAlias, long id) {
        if (customAlias != null && !customAlias.isBlank()) {
            return customAlias;
        }
        return Base62Encoder.encode(id);
    }

    private void validateUrl(String url) {
        try {
            URI uri = new URI(url);
            if (uri.getScheme() == null || uri.getHost() == null) {
                throw new InvalidUrlException(url);
            }
            if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) {
                throw new InvalidUrlException(url);
            }
        } catch (URISyntaxException e) {
            throw new InvalidUrlException(url);
        }
    }

    private UrlDto.Response toResponse(UrlMapping mapping) {
        return new UrlDto.Response(
                mapping.getShortCode(),
                properties.getBaseUrl() + "/" + mapping.getShortCode(),
                mapping.getLongUrl(),
                mapping.getCreatedAt(),
                mapping.getExpiresAt()
        );
    }

    public static class InvalidUrlException extends RuntimeException {
        public InvalidUrlException(String url) {
            super("Invalid URL: " + url);
        }
    }

    public static class UrlNotFoundException extends RuntimeException {
        public UrlNotFoundException(String code) {
            super("URL not found: " + code);
        }
    }

    public static class DuplicateAliasException extends RuntimeException {
        public DuplicateAliasException(String alias) {
            super("Custom alias already exists: " + alias);
        }
    }
}
