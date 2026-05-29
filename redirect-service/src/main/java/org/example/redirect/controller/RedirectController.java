package org.example.redirect.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.example.common.kafka.ClickEvent;
import org.example.common.model.UrlCacheEntry;
import org.example.common.ratelimit.TokenBucketRateLimiter;
import org.example.redirect.cache.MultiLevelUrlCache;
import org.example.redirect.metrics.RedirectMetrics;
import org.example.redirect.publisher.ClickEventPublisher;
import io.micrometer.core.instrument.Timer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;

@RestController
public class RedirectController {

    private final MultiLevelUrlCache urlCache;
    private final ClickEventPublisher clickEventPublisher;
    private final TokenBucketRateLimiter rateLimiter;
    private final RedirectMetrics redirectMetrics;

    public RedirectController(
            MultiLevelUrlCache urlCache,
            ClickEventPublisher clickEventPublisher,
            TokenBucketRateLimiter rateLimiter,
            RedirectMetrics redirectMetrics) {
        this.urlCache = urlCache;
        this.clickEventPublisher = clickEventPublisher;
        this.rateLimiter = rateLimiter;
        this.redirectMetrics = redirectMetrics;
    }

    @GetMapping("/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code, HttpServletRequest request) {
        Timer.Sample sample = redirectMetrics.startTimer();
        try {
            return doRedirect(code, request);
        } finally {
            redirectMetrics.stopTimer(sample);
        }
    }

    private ResponseEntity<Void> doRedirect(String code, HttpServletRequest request) {
        checkRateLimit(request);

        Optional<UrlCacheEntry> entry = urlCache.resolve(code);
        if (entry.isEmpty()) {
            throw new UrlNotFoundException(code);
        }

        UrlCacheEntry resolved = entry.get();
        if (resolved.isExpired(Instant.now())) {
            urlCache.invalidate(code);
            throw new UrlExpiredException(code);
        }

        clickEventPublisher.publish(new ClickEvent(
                code,
                Instant.now(),
                request.getRemoteAddr(),
                request.getHeader(HttpHeaders.USER_AGENT),
                request.getHeader(HttpHeaders.REFERER)
        ));

        redirectMetrics.recordRedirect();
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(resolved.longUrl()))
                .build();
    }

    private void checkRateLimit(HttpServletRequest request) {
        String clientIp = request.getRemoteAddr();
        if (!rateLimiter.tryAcquire("redirect:" + clientIp)) {
            redirectMetrics.recordRateLimitRejected();
            throw new RateLimitExceededException(rateLimiter.retryAfterSeconds());
        }
    }

    public static class UrlNotFoundException extends RuntimeException {
        public UrlNotFoundException(String code) {
            super("Short code not found: " + code);
        }
    }

    public static class UrlExpiredException extends RuntimeException {
        public UrlExpiredException(String code) {
            super("Short code expired: " + code);
        }
    }

    public static class RateLimitExceededException extends RuntimeException {
        private final int retryAfterSeconds;

        public RateLimitExceededException(int retryAfterSeconds) {
            super("Rate limit exceeded");
            this.retryAfterSeconds = retryAfterSeconds;
        }

        public int getRetryAfterSeconds() {
            return retryAfterSeconds;
        }
    }
}

@RestControllerAdvice
class RedirectExceptionHandler {

    @ExceptionHandler(RedirectController.UrlNotFoundException.class)
    public ProblemDetail handleNotFound(RedirectController.UrlNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(RedirectController.UrlExpiredException.class)
    public ProblemDetail handleExpired(RedirectController.UrlExpiredException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, ex.getMessage());
    }

    @ExceptionHandler(RedirectController.RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleRateLimit(RedirectController.RateLimitExceededException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(detail);
    }
}
