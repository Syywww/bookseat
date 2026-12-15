package com.syw.bookseat.dto;

import lombok.Data;

import java.util.List;

@Data
public class SeatBatchRequest {
    private List<Integer> excludeRows;
    private List<Integer> excludeCols;
    private Integer type;
}
