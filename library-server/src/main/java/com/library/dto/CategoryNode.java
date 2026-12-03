package com.library.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类树节点，包含该分类的图书数量和直接子分类。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class CategoryNode {

    private Integer id;
    private Integer parentId;
    private String categoryName;
    private Integer sortNo;
    private String description;
    private Integer bookCount;
    private List<CategoryNode> children = new ArrayList<>();
}