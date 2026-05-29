package org.example.common.sharding;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

public final class ShardRouter {

    private final int shardCount;

    public ShardRouter(int shardCount) {
        if (shardCount < 1) {
            throw new IllegalArgumentException("shardCount must be >= 1");
        }
        this.shardCount = shardCount;
    }

    public int resolveShard(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        CRC32 crc32 = new CRC32();
        crc32.update(key.getBytes(StandardCharsets.UTF_8));
        long hash = crc32.getValue();
        return (int) Math.floorMod(hash, shardCount);
    }

    public int shardCount() {
        return shardCount;
    }
}
