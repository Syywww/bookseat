package com.syw.bookseat.controller;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PingController {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    public PingController(JdbcTemplate jdbcTemplate, StringRedisTemplate redisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("app", "ok");

        try {
            Integer one = jdbcTemplate.queryForObject("select 1", Integer.class);
            result.put("db", Integer.valueOf(1).equals(one) ? "ok" : "fail");
        } catch (Exception e) {
            result.put("db", "fail: " + e.getMessage());
        }

        try {
            redisTemplate.opsForValue().set("ping:test", "1", Duration.ofSeconds(10));
            String value = redisTemplate.opsForValue().get("ping:test");
            result.put("redis", "1".equals(value) ? "ok" : "fail");
        } catch (Exception e) {
            result.put("redis", "fail: " + e.getMessage());
        }

        result.put("time", LocalDateTime.now());
        return result;
    }
}
