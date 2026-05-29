package org.example.redirect.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class RedirectMetrics {

    private final Counter redirectTotal;
    private final Counter cacheHitL1;
    private final Counter cacheMiss;
    private final Counter rateLimitRejected;
    private final Timer redirectLatency;

    public RedirectMetrics(MeterRegistry registry) {
        this.redirectTotal = registry.counter("redirect.requests.total");
        this.cacheHitL1 = registry.counter("redirect.cache.l1.hits");
        this.cacheMiss = registry.counter("redirect.cache.miss");
        this.rateLimitRejected = registry.counter("redirect.ratelimit.rejected");
        this.redirectLatency = registry.timer("redirect.latency");
    }

    public void recordRedirect() {
        redirectTotal.increment();
    }

    public void recordL1Hit() {
        cacheHitL1.increment();
    }

    public void recordCacheMiss() {
        cacheMiss.increment();
    }

    public void recordRateLimitRejected() {
        rateLimitRejected.increment();
    }

    public Timer.Sample startTimer() {
        return Timer.start();
    }

    public void stopTimer(Timer.Sample sample) {
        sample.stop(redirectLatency);
    }
}
