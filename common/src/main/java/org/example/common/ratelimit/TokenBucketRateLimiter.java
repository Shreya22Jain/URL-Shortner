package org.example.common.ratelimit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.Collections;
import java.util.List;

public class TokenBucketRateLimiter {

    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refill_rate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local requested = tonumber(ARGV[4])

            local data = redis.call('HMGET', key, 'tokens', 'last_refill')
            local tokens = tonumber(data[1])
            local last_refill = tonumber(data[2])

            if tokens == nil then
                tokens = capacity
                last_refill = now
            end

            local elapsed = math.max(0, now - last_refill)
            local refill = elapsed * refill_rate
            tokens = math.min(capacity, tokens + refill)
            last_refill = now

            local allowed = 0
            if tokens >= requested then
                tokens = tokens - requested
                allowed = 1
            end

            redis.call('HMSET', key, 'tokens', tokens, 'last_refill', last_refill)
            redis.call('EXPIRE', key, math.ceil(capacity / refill_rate) + 1)

            return allowed
            """;

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> script;
    private final double capacity;
    private final double refillPerSecond;

    public TokenBucketRateLimiter(StringRedisTemplate redisTemplate, double capacity, double refillPerSecond) {
        this.redisTemplate = redisTemplate;
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.script = new DefaultRedisScript<>(LUA_SCRIPT, Long.class);
    }

    public boolean tryAcquire(String key) {
        return tryAcquire(key, 1);
    }

    public boolean tryAcquire(String key, int tokens) {
        long now = System.currentTimeMillis();
        List<String> keys = Collections.singletonList("ratelimit:" + key);
        Long result = redisTemplate.execute(
                script,
                keys,
                String.valueOf(capacity),
                String.valueOf(refillPerSecond / 1000.0),
                String.valueOf(now),
                String.valueOf(tokens)
        );
        return result != null && result == 1L;
    }

    public int retryAfterSeconds() {
        return (int) Math.ceil(capacity / refillPerSecond);
    }
}
