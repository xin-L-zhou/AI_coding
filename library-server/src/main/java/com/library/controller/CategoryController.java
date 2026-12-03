package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.RequirePermission;
import com.library.dto.CategoryNode;
import com.library.dto.CategoryQuery;
import com.library.entity.Category;
import com.library.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类管理控制器，负责分类请求参数校验和统一响应。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@RequirePermission("category:list")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    /**
     * 查询分类树。
     * @param query 分类筛选条件
     * @return 分类树响应
     */
    public ApiResponse<List<CategoryNode>> listCategoryTree(CategoryQuery query) {
        if (query == null || (query.getParentId() != null && query.getParentId() < 0)) {
            throw new IllegalArgumentException("上级分类ID不正确");
        }
        return ApiResponse.success(categoryService.listCategoryTree(query));
    }

    @GetMapping("/{id}")
    /**
     * 查询分类详情。
     * @param id 分类ID
     * @return 分类详情响应
     */
    public ApiResponse<Category> getCategory(@PathVariable Integer id) {
        validateId(id);
        return ApiResponse.success(categoryService.getCategoryById(id));
    }

    @PostMapping
    @RequirePermission("category:create")
    /**
     * 新增图书分类。
     * @param category 分类信息
     * @return 新增分类ID
     */
    public ApiResponse<Integer> addCategory(@RequestBody Category category) {
        validateCategory(category);
        return ApiResponse.success(categoryService.addCategory(category));
    }

    @PutMapping("/{id}")
    @RequirePermission("category:update")
    /**
     * 修改图书分类。
     * @param id 分类ID
     * @param category 分类信息
     * @return 空数据响应
     */
    public ApiResponse<Void> updateCategory(@PathVariable Integer id, @RequestBody Category category) {
        validateId(id);
        validateCategory(category);
        categoryService.updateCategory(id, category);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("category:delete")
    /**
     * 删除符合约束的图书分类。
     * @param id 分类ID
     * @return 空数据响应
     */
    public ApiResponse<Void> deleteCategory(@PathVariable Integer id) {
        validateId(id);
        categoryService.deleteCategory(id);
        return ApiResponse.success(null);
    }

    private void validateId(Integer id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("分类ID不正确");
        }
    }

    private void validateCategory(Category category) {
        if (category == null || category.getCategoryName() == null
                || category.getCategoryName().isBlank()) {
            throw new IllegalArgumentException("分类名称不能为空");
        }
        if (category.getParentId() != null && category.getParentId() < 1) {
            throw new IllegalArgumentException("上级分类ID不正确");
        }
    }
}