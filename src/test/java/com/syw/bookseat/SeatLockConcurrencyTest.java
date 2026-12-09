package com.syw.bookseat;

import com.syw.bookseat.service.SeatLockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class SeatLockConcurrencyTest {

    @Autowired
    SeatLockService seatLockService;

    @Test
    void onlyOneThreadShouldWin() throws Exception {
        int threads = 100;
        long seatId = System.currentTimeMillis() % 100000;
        List<String> slots = List.of("test#" + UUID.randomUUID());

        ExecutorService pool = Executors.newFixedThreadPool(32);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    if (seatLockService.lock(seatId, slots, UUID.randomUUID().toString())) {
                        success.incrementAndGet();
                    }
                } catch (Exception ignored) {
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        System.out.println(">>> 并发测试结果: 成功线程数 = " + success.get() + " / " + threads);
        assertEquals(1, success.get(), "100 个线程抢同一座位，只能有 1 个成功");
    }
}
