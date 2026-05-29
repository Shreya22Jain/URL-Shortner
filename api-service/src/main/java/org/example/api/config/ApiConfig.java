package org.example.api.config;

import org.example.common.ratelimit.TokenBucketRateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class ApiConfig {

    @Bean
    public TokenBucketRateLimiter apiRateLimiter(
            StringRedisTemplate redisTemplate,
            @Value("${rate-limit.api.capacity}") double capacity,
            @Value("${rate-limit.api.refill-per-second}") double refillPerSecond) {
        return new TokenBucketRateLimiter(redisTemplate, capacity, refillPerSecond);
    }
}
