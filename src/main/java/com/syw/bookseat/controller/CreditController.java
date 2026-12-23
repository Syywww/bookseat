package com.syw.bookseat.controller;

import com.syw.bookseat.security.AuthUtil;
import com.syw.bookseat.service.CreditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/credit")
public class CreditController {

    private final CreditService creditService;

    public CreditController(CreditService creditService) {
        this.creditService = creditService;
    }

    @GetMapping("/my")
    public ResponseEntity<?> my(HttpServletRequest request) {
        Long userId = AuthUtil.userId(request);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("creditScore", creditService.getScore(userId));
        m.put("minScore", creditService.getMinScore());
        m.put("records", creditService.listRecords(userId));
        return ResponseEntity.ok(m);
    }
}
