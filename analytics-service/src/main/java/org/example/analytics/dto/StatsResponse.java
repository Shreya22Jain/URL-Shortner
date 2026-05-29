package org.example.analytics.dto;

import java.time.Instant;
import java.util.List;

public record StatsResponse(
        String shortCode,
        long clickCount,
        List<ClickSummary> recentClicks
) {
    public record ClickSummary(
            Instant clickedAt,
            String clientIp,
            String userAgent,
            String referrer
    ) {
    }
}
