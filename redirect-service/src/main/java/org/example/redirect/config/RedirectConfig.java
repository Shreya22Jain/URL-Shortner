package org.example.redirect.config;

import org.example.common.ratelimit.TokenBucketRateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class RedirectConfig {

    @Bean
    public TokenBucketRateLimiter redirectRateLimiter(
            StringRedisTemplate redisTemplate,
            @Value("${rate-limit.redirect.capacity}") double capacity,
            @Value("${rate-limit.redirect.refill-per-second}") double refillPerSecond) {
        return new TokenBucketRateLimiter(redisTemplate, capacity, refillPerSecond);
    }

    @Bean(name = "clickEventExecutor")
    public Executor clickEventExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(10000);
        executor.setThreadNamePrefix("click-event-");
        executor.initialize();
        return executor;
    }
}
