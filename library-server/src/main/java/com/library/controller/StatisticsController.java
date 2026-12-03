package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.RequirePermission;
import com.library.dto.BorrowTrendItem;
import com.library.dto.CategoryBorrowRatioItem;
import com.library.dto.HotBookItem;
import com.library.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 数据统计接口，仅向具有 statistics:view 权限的用户开放。
 *
 * 三个接口统一按 borrow 表的借出记录统计，包含未归还和已归还记录；
 * 以 borrow_time 为统计时间，startDate 和 endDate 均为包含当天的自然日期，
 * 实际查询范围为 [startDate 00:00:00, endDate + 1 天 00:00:00)。
 * 分类筛选按图书当前所属分类计算，不向上级分类汇总。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
@RequirePermission("statistics:view")
public class StatisticsController {

    private static final Set<String> SUPPORTED_PERIODS = Set.of("DAY", "WEEK", "MONTH");

    private final StatisticsService statisticsService;

    /**
     * 借阅量时间序列。DAY 按自然日，WEEK 按周一至周日，MONTH 按自然月；
     * 周/月标签使用周期首日，跨边界的周期只统计请求日期范围内的借出记录，缺失周期补零。
     * @param period 统计粒度
     * @param startDate 开始日期，包含当天
     * @param endDate 结束日期，包含当天
     * @param categoryId 图书分类ID，可为空
     * @return 借阅趋势统计项
     */
    @GetMapping("/borrow-trend")
    public ApiResponse<List<BorrowTrendItem>> getBorrowTrend(
            @RequestParam(defaultValue = "DAY") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer categoryId) {
        validateQuery(startDate, endDate, categoryId);
        String normalizedPeriod = period.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_PERIODS.contains(normalizedPeriod)) {
            throw new IllegalArgumentException("统计粒度仅支持 DAY、WEEK、MONTH");
        }
        return ApiResponse.success(statisticsService.getBorrowTrend(normalizedPeriod, startDate, endDate, categoryId));
    }

    /**
     * 分类借阅量及占比。占比 = 当前分类借出记录数 / 筛选结果总借出记录数 × 100%，
     * 百分比保留两位小数，仅返回时间范围内存在借出记录的分类。
     * @param startDate 开始日期，包含当天
     * @param endDate 结束日期，包含当天
     * @param categoryId 图书分类ID，可为空
     * @return 分类借阅统计项
     */
    @GetMapping("/category-ratio")
    public ApiResponse<List<CategoryBorrowRatioItem>> getCategoryRatio(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer categoryId) {
        validateQuery(startDate, endDate, categoryId);
        return ApiResponse.success(statisticsService.getCategoryRatio(startDate, endDate, categoryId));
    }

    /**
     * 热门图书 TopN。同一本图书的每条借出记录计一次，续借和归还不增加次数；
     * 按借阅次数降序、图书 ID 升序排列，limit 范围为 1 至 50。
     * @param startDate 开始日期，包含当天
     * @param endDate 结束日期，包含当天
     * @param categoryId 图书分类ID，可为空
     * @param limit 返回数量上限
     * @return 热门图书统计项
     */
    @GetMapping("/hot-books")
    public ApiResponse<List<HotBookItem>> getHotBooks(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(defaultValue = "10") Integer limit) {
        validateQuery(startDate, endDate, categoryId);
        if (limit == null || limit < 1 || limit > 50) {
            throw new IllegalArgumentException("TopN 数量必须在 1 至 50 之间");
        }
        return ApiResponse.success(statisticsService.getHotBooks(startDate, endDate, categoryId, limit));
    }

    private void validateQuery(LocalDate startDate, LocalDate endDate, Integer categoryId) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("统计开始日期和结束日期不能为空");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("统计结束日期不能早于开始日期");
        }
        if (categoryId != null && categoryId <= 0) {
            throw new IllegalArgumentException("分类 ID 必须为正整数");
        }
    }
}