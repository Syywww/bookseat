package com.syw.bookseat.common;

public final class OrderStatus {

    private OrderStatus() {
    }

    public static final String CREATED = "CREATED";
    public static final String PAID = "PAID";
    public static final String CANCELLED = "CANCELLED";
    public static final String TIMEOUT = "TIMEOUT";
    public static final String NO_SHOW = "NO_SHOW";
    public static final String CHECKED_IN = "CHECKED_IN";
    public static final String COMPLETED = "COMPLETED";
}
