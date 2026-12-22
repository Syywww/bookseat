package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.dto.CreateOrderRequest;
import com.syw.bookseat.dto.WaitlistJoinRequest;
import com.syw.bookseat.entity.WaitlistEntry;
import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.OrderService;
import com.syw.bookseat.service.WaitlistService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistService waitlistService;
    private final OrderService orderService;

    public WaitlistController(WaitlistService waitlistService, OrderService orderService) {
        this.waitlistService = waitlistService;
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<?> join(@RequestBody WaitlistJoinRequest req, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(waitlistService.join(AuthUtil.userId(request), req));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        }
    }

    @GetMapping("/my")
    public ResponseEntity<?> my(HttpServletRequest request) {
        return ResponseEntity.ok(waitlistService.listMy(AuthUtil.userId(request)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable Long id, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(waitlistService.cancel(AuthUtil.userId(request), id));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        } catch (SecurityException e) {
            return Rest.fail(403, e.getMessage());
        }
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<?> confirm(@PathVariable Long id, HttpServletRequest request) {
        Long userId = AuthUtil.userId(request);
        try {
            WaitlistEntry entry = waitlistService.getEntry(id);
            if (!entry.getUserId().equals(userId)) {
                return Rest.fail(403, "无权操作该候补");
            }
            if ("CONFIRMED".equals(entry.getStatus())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("entryId", id);
                m.put("existed", true);
                return ResponseEntity.ok(m);
            }
            if (!"OFFERED".equals(entry.getStatus())) {
                return Rest.badRequest("当前候补状态不可确认");
            }
            if (entry.getExpireAt() != null && LocalDateTime.now().isAfter(entry.getExpireAt())) {
                waitlistService.markExpired(id);
                return Rest.badRequest("补位已超时");
            }

            CreateOrderRequest req = new CreateOrderRequest();
            req.setSeatId(entry.getSeatId());
            req.setSlotIds(List.of(entry.getSlotId()));
            req.setRequestId("waitlist-" + id);
            try {
                Map<String, Object> order = orderService.create(userId, req);
                waitlistService.markConfirmed(id);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("entryId", id);
                m.put("status", "CONFIRMED");
                m.put("order", order);
                return ResponseEntity.ok(m);
            } catch (IllegalStateException ex) {
                waitlistService.markExpired(id);
                return Rest.fail(409, "补位失败，座位已被占用");
            }
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        }
    }
}
