package com.syw.bookseat.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest {
    private Long seatId;
    private List<Long> slotIds;
    private String requestId;
}
