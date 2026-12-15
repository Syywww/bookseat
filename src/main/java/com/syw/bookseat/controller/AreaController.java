package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.dto.AreaCreateRequest;
import com.syw.bookseat.dto.SeatBatchRequest;
import com.syw.bookseat.entity.Seat;
import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.SeatService;
import com.syw.bookseat.service.VenueService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/areas")
public class AreaController {

    private final VenueService venueService;
    private final SeatService seatService;

    public AreaController(VenueService venueService, SeatService seatService) {
        this.venueService = venueService;
        this.seatService = seatService;
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @RequestBody AreaCreateRequest req,
                                    HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            return ResponseEntity.ok(venueService.updateArea(id, req));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        }
    }

    @PostMapping("/{areaId}/seats/batch")
    public ResponseEntity<?> batchCreate(@PathVariable Long areaId,
                                         @RequestBody(required = false) SeatBatchRequest req,
                                         HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            int count = seatService.batchCreate(areaId, req == null ? new SeatBatchRequest() : req);
            return ResponseEntity.ok(Map.of("success", true, "count", count, "message", "生成成功"));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        }
    }

    @GetMapping("/{areaId}/seats")
    public List<Seat> seats(@PathVariable Long areaId) {
        return seatService.listByArea(areaId);
    }
}
