package com.syw.bookseat.dto;

import lombok.Data;

@Data
public class AreaCreateRequest {
    private String name;
    private Integer rowCount;
    private Integer colCount;
}
