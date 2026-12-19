// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.security;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

public final class RateLimiter {
    private record Window(long minuteEpoch, int count) {
    }

    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows;

    public RateLimiter(Clock clock) {
        this.clock = clock;
        this.windows = new ConcurrentHashMap<>();
    }

    public boolean allow(String key, int limitPerMinute) {
        long minute = Instant.now(clock).getEpochSecond() / 60;
        Window window = windows.compute(key, (ignored, current) -> {
            if (current == null || current.minuteEpoch != minute) {
                return new Window(minute, 1);
            }
            return new Window(minute, current.count + 1);
        });
        return window.count <= limitPerMinute;
    }
}
