package com.syw.bookseat.vo;

import lombok.Data;

import java.util.List;

@Data
public class SeatMapVO {
    private Long areaId;
    private String areaName;
    private Integer rowCount;
    private Integer colCount;
    private Long slotId;
    private List<SeatCellVO> cells;
}
