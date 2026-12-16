package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.dto.SlotGenerateRequest;
import com.syw.bookseat.entity.TimeSlot;
import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.TimeSlotService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/venues/{venueId}/slots")
public class SlotController {

    private final TimeSlotService timeSlotService;

    public SlotController(TimeSlotService timeSlotService) {
        this.timeSlotService = timeSlotService;
    }

    @PostMapping("/generate")
    public ResponseEntity<?> generate(@PathVariable Long venueId,
                                      @RequestBody SlotGenerateRequest req,
                                      HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            int count = timeSlotService.generate(venueId, req.getDate());
            return ResponseEntity.ok(Map.of("success", true, "count", count));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        }
    }

    @GetMapping
    public List<TimeSlot> list(@PathVariable Long venueId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return timeSlotService.list(venueId, date);
    }
}
