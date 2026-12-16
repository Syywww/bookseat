package com.syw.bookseat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("seat_slot")
public class SeatSlot {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long seatId;
    private Long slotId;
    private String status;
    private Long orderId;
    private Integer version;
    private LocalDateTime updatedAt;
}
