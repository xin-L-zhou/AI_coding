package com.library.dto;

import lombok.Data;

/**
 * 逾期记录分页查询参数，处理状态区分当前逾期与历史处理记录。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class OverdueQuery {
    private Integer userId;
    private Integer minOverdueDays;
    private Integer maxOverdueDays;
    private String processStatus = "PENDING";
    private Integer pageNum = 1;
    private Integer pageSize = 10;

    public long getOffset() {
        return (long) (pageNum - 1) * pageSize;
    }
}