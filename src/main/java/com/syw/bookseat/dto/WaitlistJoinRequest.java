package com.syw.bookseat.dto;

import lombok.Data;

@Data
public class WaitlistJoinRequest {
    private Long seatId;
    private Long slotId;
}
