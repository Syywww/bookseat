package com.syw.bookseat.controller;

import com.syw.bookseat.service.SeatLockService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/seat")
public class SeatLockController {

    private final SeatLockService seatLockService;

    public SeatLockController(SeatLockService seatLockService) {
        this.seatLockService = seatLockService;
    }

    @PostMapping("/lock")
    public Map<String, Object> lock(@RequestParam long seatId,
                                    @RequestParam List<String> slots,
                                    @RequestParam(required = false) String requestId) {
        String rid = (requestId == null || requestId.isBlank()) ? UUID.randomUUID().toString() : requestId;
        boolean ok = seatLockService.lock(seatId, slots, rid);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", ok);
        result.put("requestId", rid);
        result.put("message", ok ? "锁定成功" : "座位已被占用");
        return result;
    }

    @PostMapping("/release")
    public Map<String, Object> release(@RequestParam long seatId,
                                       @RequestParam List<String> slots,
                                       @RequestParam String requestId) {
        boolean ok = seatLockService.release(seatId, slots, requestId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", ok);
        return result;
    }

    @GetMapping("/ttl")
    public Map<String, Object> ttl(@RequestParam long seatId, @RequestParam String slot) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("key", SeatLockService.key(seatId, slot));
        result.put("ttlMillis", seatLockService.ttlMillis(seatId, slot));
        return result;
    }
}
