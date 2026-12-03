package com.library.mapper;

import com.library.dto.CategoryNode;
import com.library.dto.CategoryQuery;
import com.library.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 分类数据访问接口，负责分类树查询及分类维护 SQL。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Mapper
public interface CategoryMapper {

    /** @param query 分类筛选条件 @return 包含图书数量的分类节点 */
    List<CategoryNode> selectTreeList(@Param("query") CategoryQuery query);

    /** @param id 分类ID @return 分类实体 */
    Category selectById(Integer id);

    /** @param categoryName 分类名称 @param excludeId 唯一性校验时排除的分类ID @return 同名分类数量 */
    int countByName(@Param("categoryName") String categoryName, @Param("excludeId") Integer excludeId);

    /** @param parentId 父分类ID @return 直接子分类数量 */
    int countChildren(Integer parentId);

    /** @param categoryId 分类ID @return 当前分类下的图书数量 */
    int countBooks(Integer categoryId);

    /**
     * 判断目标分类是否位于指定分类的后代路径中，用于阻止循环层级。
     *
     * @param ancestorId 可能的祖先分类ID
     * @param categoryId 目标分类ID
     * @return 匹配的后代节点数量
     */
    int countDescendantById(@Param("ancestorId") Integer ancestorId,
                            @Param("categoryId") Integer categoryId);

    /** @param category 分类实体 @return 受影响行数 */
    int insert(Category category);

    /** @param category 分类实体 @return 受影响行数 */
    int update(Category category);

    /** @param id 分类ID @return 受影响行数 */
    int deleteById(Integer id);
}