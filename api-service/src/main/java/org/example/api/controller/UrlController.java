package org.example.api.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.example.api.dto.UrlDto;
import org.example.api.service.UrlCreateService;
import org.example.common.ratelimit.TokenBucketRateLimiter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/urls")
public class UrlController {

    private final UrlCreateService urlCreateService;
    private final TokenBucketRateLimiter rateLimiter;

    public UrlController(UrlCreateService urlCreateService, TokenBucketRateLimiter rateLimiter) {
        this.urlCreateService = urlCreateService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    public ResponseEntity<UrlDto.Response> create(
            @Valid @RequestBody UrlDto.CreateRequest request,
            HttpServletRequest httpRequest) {
        checkRateLimit(httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(urlCreateService.create(request));
    }

    @GetMapping("/{code}")
    public UrlDto.Response get(@PathVariable String code) {
        return urlCreateService.getByCode(code);
    }

    @GetMapping("/{code}/stats")
    public UrlDto.StatsResponse stats(@PathVariable String code) {
        return urlCreateService.getStats(code);
    }

    private void checkRateLimit(HttpServletRequest request) {
        String clientIp = request.getRemoteAddr();
        if (!rateLimiter.tryAcquire("api:" + clientIp)) {
            throw new RateLimitExceededException(rateLimiter.retryAfterSeconds());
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
