package com.library.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 借阅记录分页查询参数，日期范围按借阅时间筛选。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class BorrowQuery {
    private Integer userId;
    private String readerKeyword;
    private String bookKeyword;
    private String status;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Integer pageNum = 1;
    private Integer pageSize = 10;

    public long getOffset() {
        return (long) (pageNum - 1) * pageSize;
    }
}