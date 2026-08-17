package com.example.wechat.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class BluecardRateLimiter {

    private static final long WINDOW_MILLIS = 60_000L;
    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final Clock clock;

    public BluecardRateLimiter() {
        this(Clock.systemUTC());
    }

    BluecardRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public boolean tryAcquire(String key, int configuredLimit) {
        int limit = Math.max(1, configuredLimit);
        long now = clock.millis();
        WindowCounter counter = counters.computeIfAbsent(key, ignored -> new WindowCounter(now));
        boolean allowed = counter.tryAcquire(now, limit);
        if (counters.size() > 10_000) {
            counters.entrySet().removeIf(entry -> now - entry.getValue().windowStartedAt() > WINDOW_MILLIS * 2);
        }
        return allowed;
    }

    private static final class WindowCounter {
        private long windowStartedAt;
        private int count;

        private WindowCounter(long windowStartedAt) {
            this.windowStartedAt = windowStartedAt;
        }

        private synchronized boolean tryAcquire(long now, int limit) {
            if (now - windowStartedAt >= WINDOW_MILLIS) {
                windowStartedAt = now;
                count = 0;
            }
            if (count >= limit) return false;
            count++;
            return true;
        }

        private synchronized long windowStartedAt() {
            return windowStartedAt;
        }
    }
}
