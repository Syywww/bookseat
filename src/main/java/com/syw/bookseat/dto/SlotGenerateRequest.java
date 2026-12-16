package com.syw.bookseat.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class SlotGenerateRequest {
    private LocalDate date;
}
