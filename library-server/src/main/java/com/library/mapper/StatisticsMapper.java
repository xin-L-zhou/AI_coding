package com.library.mapper;

import com.library.dto.BorrowTrendItem;
import com.library.dto.CategoryBorrowRatioItem;
import com.library.dto.HotBookItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据统计 Mapper，所有查询均基于借出记录及其图书分类。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Mapper
public interface StatisticsMapper {

    /**
     * 按统计周期汇总借出记录。
     *
     * @param period 日、周或月周期类型
     * @param startTime 统计开始时间，包含边界
     * @param endTime 统计结束时间，不包含边界
     * @param categoryId 图书分类ID，可为空
     * @return 借阅趋势统计项
     */
    List<BorrowTrendItem> selectBorrowTrend(@Param("period") String period,
                                            @Param("startTime") LocalDateTime startTime,
                                            @Param("endTime") LocalDateTime endTime,
                                            @Param("categoryId") Integer categoryId);

    /**
     * 汇总各分类借出记录数量。
     *
     * @param startTime 统计开始时间，包含边界
     * @param endTime 统计结束时间，不包含边界
     * @param categoryId 图书分类ID，可为空
     * @return 分类借阅统计项
     */
    List<CategoryBorrowRatioItem> selectCategoryRatio(@Param("startTime") LocalDateTime startTime,
                                                      @Param("endTime") LocalDateTime endTime,
                                                      @Param("categoryId") Integer categoryId);

    /**
     * 按借出次数倒序查询热门图书。
     *
     * @param startTime 统计开始时间，包含边界
     * @param endTime 统计结束时间，不包含边界
     * @param categoryId 图书分类ID，可为空
     * @param limit 返回数量上限
     * @return 热门图书统计项
     */
    List<HotBookItem> selectHotBooks(@Param("startTime") LocalDateTime startTime,
                                     @Param("endTime") LocalDateTime endTime,
                                     @Param("categoryId") Integer categoryId,
                                     @Param("limit") Integer limit);
}