package com.library.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 借阅量时间序列项，periodStart 为日、周或月统计周期的起始日期。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BorrowTrendItem {

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodStart;
    private Long borrowCount;
}