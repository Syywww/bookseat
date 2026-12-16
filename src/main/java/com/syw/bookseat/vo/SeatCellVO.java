package com.syw.bookseat.vo;

import lombok.Data;

@Data
public class SeatCellVO {
    private Long seatId;
    private String seatNo;
    private Integer rowIdx;
    private Integer colIdx;
    private Integer type;
    private String status;
}
