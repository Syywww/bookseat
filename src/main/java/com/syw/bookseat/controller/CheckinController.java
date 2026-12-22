package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.dto.CheckinRequest;
import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.CheckinService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/checkin")
public class CheckinController {

    private final CheckinService checkinService;

    public CheckinController(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    @GetMapping("/{orderId}/code")
    public ResponseEntity<?> code(@PathVariable Long orderId, HttpServletRequest request) {
        try {
            return ResponseEntity.ok(checkinService.getCode(AuthUtil.userId(request), orderId));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        } catch (SecurityException e) {
            return Rest.fail(403, e.getMessage());
        }
    }

    @PostMapping("/{orderId}")
    public ResponseEntity<?> checkin(@PathVariable Long orderId,
                                     @RequestBody CheckinRequest req,
                                     HttpServletRequest request) {
        try {
            return ResponseEntity.ok(checkinService.checkin(AuthUtil.userId(request), orderId, req.getCode()));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        } catch (SecurityException e) {
            return Rest.fail(403, e.getMessage());
        }
    }
}
