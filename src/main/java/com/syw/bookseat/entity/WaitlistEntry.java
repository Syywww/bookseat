package com.syw.bookseat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("waitlist_entry")
public class WaitlistEntry {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long seatId;
    private Long slotId;
    private String status;
    private LocalDateTime enqueueAt;
    private LocalDateTime expireAt;
}
