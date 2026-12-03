package com.library.service;

import com.library.dto.CategoryNode;
import com.library.dto.CategoryQuery;
import com.library.entity.Category;

import java.util.List;

/**
 * 分类业务接口，定义分类树查询和分类维护操作。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface CategoryService {

    /**
     * 按条件查询分类并组装树形结构。
     *
     * @param query 分类名称和父级筛选条件
     * @return 分类树节点列表
     */
    List<CategoryNode> listCategoryTree(CategoryQuery query);

    /**
     * 查询分类详情。
     *
     * @param id 分类ID
     * @return 分类实体
     */
    Category getCategoryById(Integer id);

    /**
     * 新增分类并校验名称及父级关系。
     *
     * @param category 分类信息
     * @return 新增分类ID
     */
    Integer addCategory(Category category);

    /**
     * 修改分类信息并防止形成循环层级。
     *
     * @param id 分类ID
     * @param category 分类信息
     */
    void updateCategory(Integer id, Category category);

    /**
     * 删除未被子分类或图书占用的分类。
     *
     * @param id 分类ID
     */
    void deleteCategory(Integer id);
}