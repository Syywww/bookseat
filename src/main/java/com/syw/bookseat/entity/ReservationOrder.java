package com.syw.bookseat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("reservation_order")
public class ReservationOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    private String requestId;
    private Long userId;
    private Long venueId;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime expireAt;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}
