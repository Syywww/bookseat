package com.syw.bookseat.controller;

import com.syw.bookseat.common.Rest;
import com.syw.bookseat.dto.AreaCreateRequest;
import com.syw.bookseat.entity.Area;
import com.syw.bookseat.entity.Venue;
import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.VenueService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/venues")
public class VenueController {

    private final VenueService venueService;

    public VenueController(VenueService venueService) {
        this.venueService = venueService;
    }

    @GetMapping
    public List<Venue> list() {
        return venueService.list();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(venueService.get(id));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        }
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Venue req, HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            return ResponseEntity.ok(venueService.create(req));
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Venue req, HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            return ResponseEntity.ok(venueService.update(id, req));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> disable(@PathVariable Long id, HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            venueService.disable(id);
            return ResponseEntity.ok(Map.of("success", true, "message", "已下架"));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        }
    }

    @GetMapping("/{venueId}/areas")
    public ResponseEntity<?> areas(@PathVariable Long venueId) {
        try {
            return ResponseEntity.ok(venueService.listAreas(venueId));
        } catch (IllegalArgumentException e) {
            return Rest.notFound(e.getMessage());
        }
    }

    @PostMapping("/{venueId}/areas")
    public ResponseEntity<?> createArea(@PathVariable Long venueId,
                                        @RequestBody AreaCreateRequest req,
                                        HttpServletRequest request) {
        if (!AuthUtil.isAdmin(request)) {
            return Rest.forbidden();
        }
        try {
            Area area = venueService.createArea(venueId, req);
            return ResponseEntity.ok(area);
        } catch (IllegalArgumentException e) {
            return Rest.badRequest(e.getMessage());
        }
    }
}
