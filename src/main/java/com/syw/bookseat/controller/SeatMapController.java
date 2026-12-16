package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.service.SeatMapService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/areas")
public class SeatMapController {

    private final SeatMapService seatMapService;

    public SeatMapController(SeatMapService seatMapService) {
        this.seatMapService = seatMapService;
    }

    @GetMapping("/{areaId}/seat-map")
    public ResponseEntity<?> seatMap(@PathVariable Long areaId, @RequestParam Long slotId) {
        try {
            return ResponseEntity.ok(seatMapService.getMap(areaId, slotId));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        }
    }
}
