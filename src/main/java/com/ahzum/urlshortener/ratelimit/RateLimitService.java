package com.ahzum.urlshortener.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final Duration REDIS_BACKOFF = Duration.ofSeconds(30);

    private final StringRedisTemplate redisTemplate;
    private final RateLimitProperties properties;
    private final Clock clock;
    private final Map<String, Window> fallbackWindows = new ConcurrentHashMap<>();
    private volatile Instant redisDisabledUntil = Instant.EPOCH;

    public RateLimitService(StringRedisTemplate redisTemplate, RateLimitProperties properties, Clock clock) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
        this.clock = clock;
    }

    public boolean allowCreate(String clientIp) {
        int limit = properties.createPerMinute();
        if (limit <= 0) {
            return true;
        }

        String key = "rate:create-url:" + clientIp;
        Instant now = Instant.now(clock);
        if (now.isBefore(redisDisabledUntil)) {
            return allowInMemory(key, limit, now);
        }

        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (Long.valueOf(1).equals(count)) {
                redisTemplate.expire(key, WINDOW);
            }
            return count == null || count <= limit;
        } catch (RuntimeException ex) {
            redisDisabledUntil = now.plus(REDIS_BACKOFF);
            return allowInMemory(key, limit, now);
        }
    }

    private boolean allowInMemory(String key, int limit, Instant now) {
        Window updated = fallbackWindows.compute(key, (ignored, existing) -> {
            if (existing == null || !existing.expiresAt().isAfter(now)) {
                return new Window(now.plus(WINDOW), 1);
            }
            return new Window(existing.expiresAt(), existing.count() + 1);
        });
        return updated.count() <= limit;
    }

    private record Window(Instant expiresAt, int count) {
    }
}
