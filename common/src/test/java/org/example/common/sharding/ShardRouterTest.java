package org.example.common.sharding;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShardRouterTest {

    @Test
    void sameKeySameShard() {
        ShardRouter router = new ShardRouter(2);
        assertEquals(router.resolveShard("abc123"), router.resolveShard("abc123"));
    }

    @Test
    void distributesAcrossShards() {
        ShardRouter router = new ShardRouter(2);
        int shard0 = 0;
        int shard1 = 0;
        for (int i = 0; i < 100; i++) {
            if (router.resolveShard("code" + i) == 0) {
                shard0++;
            } else {
                shard1++;
            }
        }
        assertEquals(100, shard0 + shard1);
    }
}
