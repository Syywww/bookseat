package com.syw.bookseat.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/** 压测对照实验专用：悲观锁 / 乐观锁 / Redis+Lua 三种锁方案，正式提交前可移除 */
@Service
public class ExpLockService {

    private final SeatLockService seatLockService;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final StringRedisTemplate redis;

    public ExpLockService(SeatLockService seatLockService, JdbcTemplate jdbcTemplate,
                          PlatformTransactionManager txManager, StringRedisTemplate redis) {
        this.seatLockService = seatLockService;
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(txManager);
        this.redis = redis;
    }

    public boolean tryLock(String mode, long seatId, long slotId, String requestId) {
        if ("lua".equals(mode)) {
            return seatLockService.lock(seatId, List.of(String.valueOf(slotId)), requestId);
        }
        if ("optimistic".equals(mode)) {
            int n = jdbcTemplate.update(
                    "UPDATE seat_slot SET status = 'HELD', version = version + 1 " +
                    "WHERE seat_id = ? AND slot_id = ? AND status = 'AVAILABLE'", seatId, slotId);
            return n == 1;
        }
        if ("pessimistic".equals(mode)) {
            Boolean r = transactionTemplate.execute(tx -> {
                List<String> st = jdbcTemplate.queryForList(
                        "SELECT status FROM seat_slot WHERE seat_id = ? AND slot_id = ? FOR UPDATE",
                        String.class, seatId, slotId);
                if (st.isEmpty() || !"AVAILABLE".equals(st.get(0))) {
                    return false;
                }
                jdbcTemplate.update(
                        "UPDATE seat_slot SET status = 'HELD', version = version + 1 " +
                        "WHERE seat_id = ? AND slot_id = ?", seatId, slotId);
                return true;
            });
            return Boolean.TRUE.equals(r);
        }
        throw new IllegalArgumentException("未知模式: " + mode);
    }

    /** 每次压测前重置：清 Redis 锁 + 数据库座位时段恢复 AVAILABLE */
    public void reset(long seatId, long slotId) {
        redis.delete(SeatLockService.key(seatId, String.valueOf(slotId)));
        jdbcTemplate.update(
                "INSERT INTO seat_slot (seat_id, slot_id, status, version) VALUES (?, ?, 'AVAILABLE', 0) " +
                "ON DUPLICATE KEY UPDATE status = 'AVAILABLE', order_id = NULL, version = 0",
                seatId, slotId);
    }
}
