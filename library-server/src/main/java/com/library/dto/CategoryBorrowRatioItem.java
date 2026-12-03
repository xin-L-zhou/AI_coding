package com.library.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 分类借阅占比项，ratio 为百分比数值，保留两位小数。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class CategoryBorrowRatioItem {

    private Integer categoryId;
    private String categoryName;
    private Long borrowCount;
    private BigDecimal ratio;
}