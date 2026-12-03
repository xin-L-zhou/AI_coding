package com.library.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 图书筛选和表单使用的分类选项。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class CategoryOption {

    private Integer id;
    private String categoryName;
}