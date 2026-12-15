package com.syw.bookseat.common;

import org.springframework.http.ResponseEntity;

import java.util.Map;

public final class Rest {

    private Rest() {
    }

    public static ResponseEntity<Map<String, Object>> fail(int status, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("success", false, "message", message));
    }

    public static ResponseEntity<Map<String, Object>> forbidden() {
        return fail(403, "无权限，需要管理员角色");
    }

    public static ResponseEntity<Map<String, Object>> notFound(String message) {
        return fail(404, message);
    }

    public static ResponseEntity<Map<String, Object>> badRequest(String message) {
        return fail(400, message);
    }
}
