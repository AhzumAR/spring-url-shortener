package com.ahzum.urlshortener.url;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedirectTargetCache {

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);
    private static final Duration REDIS_BACKOFF = Duration.ofSeconds(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private volatile Instant redisDisabledUntil = Instant.EPOCH;

    public RedirectTargetCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper, Clock clock) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public Optional<RedirectTarget> get(String shortCode) {
        Instant now = Instant.now(clock);
        if (now.isBefore(redisDisabledUntil)) {
            return Optional.empty();
        }

        try {
            String payload = redisTemplate.opsForValue().get(key(shortCode));
            if (payload == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(payload, RedirectTarget.class));
        } catch (JsonProcessingException ex) {
            evict(shortCode);
            return Optional.empty();
        } catch (RuntimeException ex) {
            redisDisabledUntil = now.plus(REDIS_BACKOFF);
            return Optional.empty();
        }
    }

    public void put(String shortCode, RedirectTarget target) {
        Duration ttl = ttlFor(target);
        if (ttl.isZero() || ttl.isNegative()) {
            return;
        }

        try {
            redisTemplate.opsForValue().set(key(shortCode), objectMapper.writeValueAsString(target), ttl);
        } catch (JsonProcessingException ex) {
            evict(shortCode);
        } catch (RuntimeException ex) {
            redisDisabledUntil = Instant.now(clock).plus(REDIS_BACKOFF);
        }
    }

    public void evict(String shortCode) {
        try {
            redisTemplate.delete(key(shortCode));
        } catch (RuntimeException ex) {
            redisDisabledUntil = Instant.now(clock).plus(REDIS_BACKOFF);
        }
    }

    private Duration ttlFor(RedirectTarget target) {
        if (target.expiresAt() == null) {
            return DEFAULT_TTL;
        }

        Duration untilExpiration = Duration.between(Instant.now(clock), target.expiresAt());
        if (untilExpiration.compareTo(DEFAULT_TTL) < 0) {
            return untilExpiration;
        }
        return DEFAULT_TTL;
    }

    private String key(String shortCode) {
        return "url:redirect:" + shortCode;
    }
}
