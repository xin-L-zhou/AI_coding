package com.library.service.impl;

import com.library.dto.CategoryNode;
import com.library.dto.CategoryQuery;
import com.library.entity.Category;
import com.library.mapper.CategoryMapper;
import com.library.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类业务实现类，负责树形组装、名称唯一性及删除规则校验。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;

    @Override
    public List<CategoryNode> listCategoryTree(CategoryQuery query) {
        query.setCategoryName(trimToNull(query.getCategoryName()));
        List<CategoryNode> nodes = categoryMapper.selectTreeList(query);
        Map<Integer, CategoryNode> nodeMap = new LinkedHashMap<>();
        for (CategoryNode node : nodes) {
            nodeMap.put(node.getId(), node);
        }

        List<CategoryNode> roots = new ArrayList<>();
        for (CategoryNode node : nodes) {
            CategoryNode parent = node.getParentId() == null ? null : nodeMap.get(node.getParentId());
            if (parent == null || parent.getId().equals(node.getId())) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    @Override
    public Category getCategoryById(Integer id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new IllegalArgumentException("分类不存在");
        }
        return category;
    }

    @Override
    public Integer addCategory(Category category) {
        normalizeCategory(category);
        validateCategory(category);
        validateParent(category.getParentId(), null);
        validateName(category.getCategoryName(), null);

        category.setId(null);
        category.setCreateTime(null);
        category.setUpdateTime(null);
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    public void updateCategory(Integer id, Category category) {
        getCategoryById(id);
        normalizeCategory(category);
        validateCategory(category);
        validateParent(category.getParentId(), id);
        validateName(category.getCategoryName(), id);

        category.setId(id);
        categoryMapper.update(category);
    }

    @Override
    @Transactional
    public void deleteCategory(Integer id) {
        getCategoryById(id);
        if (categoryMapper.countBooks(id) > 0) {
            throw new IllegalArgumentException("该分类下仍有图书，不允许删除");
        }
        if (categoryMapper.countChildren(id) > 0) {
            throw new IllegalArgumentException("该分类下仍有子分类，不允许删除");
        }
        categoryMapper.deleteById(id);
    }

    private void validateCategory(Category category) {
        if (category.getCategoryName().length() > 100) {
            throw new IllegalArgumentException("分类名称不能超过100个字符");
        }
        if (category.getDescription() != null && category.getDescription().length() > 255) {
            throw new IllegalArgumentException("分类说明不能超过255个字符");
        }
    }

    private void validateParent(Integer parentId, Integer currentId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(currentId)) {
            throw new IllegalArgumentException("上级分类不能选择当前分类或其子分类");
        }
        if (categoryMapper.selectById(parentId) == null) {
            throw new IllegalArgumentException("所选上级分类不存在");
        }
        if (currentId != null && categoryMapper.countDescendantById(currentId, parentId) > 0) {
            throw new IllegalArgumentException("上级分类不能选择当前分类或其子分类");
        }
    }

    private void validateName(String categoryName, Integer excludeId) {
        if (categoryMapper.countByName(categoryName, excludeId) > 0) {
            throw new IllegalArgumentException("分类名称已存在");
        }
    }

    private void normalizeCategory(Category category) {
        category.setCategoryName(category.getCategoryName().trim());
        category.setSortNo(category.getSortNo() == null ? 0 : category.getSortNo());
        category.setDescription(trimToNull(category.getDescription()));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}