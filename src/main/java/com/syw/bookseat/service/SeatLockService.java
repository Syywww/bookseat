package com.syw.bookseat.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class SeatLockService {

    private static final long TTL_MS = 15 * 60 * 1000L;

    private static final DefaultRedisScript<Long> LOCK_SCRIPT = new DefaultRedisScript<>();
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>();

    static {
        LOCK_SCRIPT.setLocation(new ClassPathResource("lua/lock_seat.lua"));
        LOCK_SCRIPT.setResultType(Long.class);
        UNLOCK_SCRIPT.setLocation(new ClassPathResource("lua/unlock_seat.lua"));
        UNLOCK_SCRIPT.setResultType(Long.class);
    }

    private final StringRedisTemplate redis;

    public SeatLockService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public static String key(long seatId, String slot) {
        return "seat:lock:" + seatId + ":" + slot;
    }

    public boolean lock(long seatId, List<String> slots, String requestId) {
        List<String> keys = slots.stream().map(s -> key(seatId, s)).toList();
        Long r = redis.execute(LOCK_SCRIPT, keys, requestId, String.valueOf(TTL_MS));
        return r != null && r == 1L;
    }

    public boolean release(long seatId, List<String> slots, String requestId) {
        boolean all = true;
        for (String s : slots) {
            Long r = redis.execute(UNLOCK_SCRIPT, List.of(key(seatId, s)), requestId);
            all &= (r != null && r == 1L);
        }
        return all;
    }

    public long ttlMillis(long seatId, String slot) {
        Long ttl = redis.getExpire(key(seatId, slot), TimeUnit.MILLISECONDS);
        return ttl == null ? -2 : ttl;
    }
}
