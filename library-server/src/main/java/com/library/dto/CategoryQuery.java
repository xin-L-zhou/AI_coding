package com.library.dto;

import lombok.Data;

/**
 * 分类树查询条件，支持按名称模糊查询和按上级分类筛选。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class CategoryQuery {

    private String categoryName;

    /** 为空查询全部，0 查询顶级分类，其他值查询指定分类的直接子分类。 */
    private Integer parentId;
}