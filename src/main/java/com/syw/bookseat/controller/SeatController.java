package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.entity.Seat;
import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.SeatService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seats")
public class SeatController {

    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @RequestBody Seat req,
                                    HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            return ResponseEntity.ok(seatService.updateSeat(id, req));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        }
    }
}
