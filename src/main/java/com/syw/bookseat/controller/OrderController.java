package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.dto.CreateOrderRequest;
import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.OrderService;
import com.syw.bookseat.service.SeatLockService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final SeatLockService seatLockService;

    public OrderController(OrderService orderService, SeatLockService seatLockService) {
        this.orderService = orderService;
        this.seatLockService = seatLockService;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreateOrderRequest req, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(orderService.create(AuthUtil.userId(request), req));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        } catch (IllegalStateException e) {
            return Rest.fail(409, e.getMessage());
        } catch (DuplicateKeyException e) {
            if (req.getSeatId() != null && req.getSlotIds() != null && req.getRequestId() != null) {
                List<String> keys = req.getSlotIds().stream().map(String::valueOf).toList();
                seatLockService.release(req.getSeatId(), keys, req.getRequestId());
            }
            return Rest.fail(409, "座位已被占用");
        }
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<?> pay(@PathVariable Long id, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(orderService.pay(AuthUtil.userId(request), id));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        } catch (SecurityException e) {
            return Rest.fail(403, e.getMessage());
        } catch (IllegalStateException e) {
            return Rest.fail(409, e.getMessage());
        }
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable Long id, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(orderService.cancel(AuthUtil.userId(request), id));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        } catch (SecurityException e) {
            return Rest.fail(403, e.getMessage());
        } catch (IllegalStateException e) {
            return Rest.fail(409, e.getMessage());
        }
    }

    @GetMapping("/my")
    public ResponseEntity<?> my(HttpServletRequest request) {
        return ResponseEntity.ok(orderService.listMy(AuthUtil.userId(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> detail(@PathVariable Long id, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(orderService.detail(AuthUtil.userId(request), id));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        } catch (SecurityException e) {
            return Rest.fail(403, e.getMessage());
        }
    }
}
