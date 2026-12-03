package com.library.service;

import com.library.dto.BorrowTrendItem;
import com.library.dto.CategoryBorrowRatioItem;
import com.library.dto.HotBookItem;

import java.time.LocalDate;
import java.util.List;

/**
 * 数据统计业务接口，统一按借出时间统计借出记录，不区分是否归还。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface StatisticsService {

    /**
     * 按日、周或月统计借出记录数量，并补齐无记录的统计周期。
     *
     * @param period 统计周期类型
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param categoryId 图书分类ID，可为空
     * @return 借阅趋势序列
     */
    List<BorrowTrendItem> getBorrowTrend(String period, LocalDate startDate, LocalDate endDate, Integer categoryId);

    /**
     * 按图书当前分类统计借出记录占比。
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param categoryId 图书分类ID，可为空
     * @return 分类借阅占比列表
     */
    List<CategoryBorrowRatioItem> getCategoryRatio(LocalDate startDate, LocalDate endDate, Integer categoryId);

    /**
     * 按借出次数统计热门图书。
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param categoryId 图书分类ID，可为空
     * @param limit 返回数量上限
     * @return 热门图书列表
     */
    List<HotBookItem> getHotBooks(LocalDate startDate, LocalDate endDate, Integer categoryId, Integer limit);
}