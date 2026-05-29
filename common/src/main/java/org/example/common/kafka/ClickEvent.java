package org.example.common.kafka;

import java.time.Instant;

public record ClickEvent(
        String shortCode,
        Instant clickedAt,
        String clientIp,
        String userAgent,
        String referrer
) {
}
