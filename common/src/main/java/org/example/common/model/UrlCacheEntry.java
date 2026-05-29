package org.example.common.model;

import java.time.Instant;

public record UrlCacheEntry(String longUrl, Instant expiresAt) {

    public boolean isExpired(Instant now) {
        return expiresAt != null && expiresAt.isBefore(now);
    }
}
