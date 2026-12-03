package com.library.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 热门图书统计项，按借出记录次数降序返回。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class HotBookItem {

    private Integer bookId;
    private String bookName;
    private String categoryName;
    private Long borrowCount;
}