package org.example.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class UrlDto {

    private UrlDto() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 2048) String longUrl,
            @Size(max = 10) String customAlias,
            Integer ttlDays
    ) {
    }

    public record Response(
            String shortCode,
            String shortUrl,
            String longUrl,
            Instant createdAt,
            Instant expiresAt
    ) {
    }

    public record StatsResponse(
            String shortCode,
            long clickCount,
            java.util.List<ClickSummary> recentClicks
    ) {
    }

    public record ClickSummary(
            Instant clickedAt,
            String clientIp,
            String userAgent,
            String referrer
    ) {
    }
}
