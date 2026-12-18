package com.ticketflow.booking.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;


@Service
public class SeatLockService {
    private static final String RELEASE_LOCK_LUA = "local lockKey = KEYS[1] local lockToken = ARGV[1] if redis.call('get', lockKey) == lockToken then return redis.call('del', lockKey) else return 0 end";
    private final StringRedisTemplate redisTemplate;
    private final Duration lockTtl;
    private final RedisScript<Long> releaseLockScript;

    public SeatLockService(StringRedisTemplate redisTemplate, @Value("${booking.seat-lock.ttl:5m}")
    Duration lockTtl) {
        this.redisTemplate = redisTemplate;
        this.lockTtl = lockTtl;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RELEASE_LOCK_LUA);
        script.setResultType(Long.class);
        this.releaseLockScript = script;
    }

    public boolean acquireLock(String eventId, String seatNumber, String lockToken) {
        requireNonBlank(eventId, "eventId must not be blank");
        requireNonBlank(seatNumber, "seatNumber must not be blank");
        requireNonBlank(lockToken, "lockToken must not be blank");
        String lockKey = buildLockKey(eventId, seatNumber);
        Boolean success = redisTemplate.opsForValue().setIfAbsent(lockKey, lockToken, lockTtl);
        return Boolean.TRUE.equals(success);
    }

    public boolean releaseLock(String eventId, String seatNumber, String lockToken) {
        requireNonBlank(eventId, "eventId must not be blank");
        requireNonBlank(seatNumber, "seatNumber must not be blank");
        requireNonBlank(lockToken, "lockToken must not be blank");
        Long result = redisTemplate.execute(releaseLockScript, List.of(buildLockKey(eventId, seatNumber)), lockToken);
        return Long.valueOf(1L).equals(result);
    }


    private String buildLockKey(String eventId, String seatNumber) {
        return "seat_lock:" + eventId + ":" + seatNumber;
    }

    private void requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
