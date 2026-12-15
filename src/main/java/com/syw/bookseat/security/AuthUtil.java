package com.syw.bookseat.security;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public final class AuthUtil {

    private AuthUtil() {
    }

    public static Long userId(HttpServletRequest request) {
        Object v = request.getAttribute("userId");
        return v instanceof Long l ? l : null;
    }

    @SuppressWarnings("unchecked")
    public static List<String> roles(HttpServletRequest request) {
        Object v = request.getAttribute("roles");
        return v instanceof List<?> list ? (List<String>) list : List.of();
    }

    public static boolean isAdmin(HttpServletRequest request) {
        List<String> roles = roles(request);
        return roles.contains("VENUE_ADMIN") || roles.contains("PLATFORM_ADMIN");
    }
}
