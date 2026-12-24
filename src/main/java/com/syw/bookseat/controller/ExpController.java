package com.syw.bookseat.controller;

import com.syw.bookseat.service.ExpLockService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/** 压测实验接口：不加鉴权，正式上线前移除 */
@RestController
@RequestMapping("/api/exp")
public class ExpController {

    private final ExpLockService expLockService;

    public ExpController(ExpLockService expLockService) {
        this.expLockService = expLockService;
    }

    @PostMapping("/lock")
    public ResponseEntity<?> lock(@RequestParam String mode,
                                  @RequestParam long seatId,
                                  @RequestParam long slotId) {
        boolean ok = expLockService.tryLock(mode, seatId, slotId, UUID.randomUUID().toString());
        if (ok) {
            return ResponseEntity.ok(Map.of("success", true));
        }
        return ResponseEntity.status(409).body(Map.of("success", false));
    }

    @PostMapping("/reset")
    public ResponseEntity<?> reset(@RequestParam long seatId, @RequestParam long slotId) {
        expLockService.reset(seatId, slotId);
        return ResponseEntity.ok(Map.of("reset", true));
    }
}
