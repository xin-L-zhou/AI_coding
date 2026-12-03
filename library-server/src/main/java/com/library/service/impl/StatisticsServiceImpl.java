package com.library.service.impl;

import com.library.dto.BorrowTrendItem;
import com.library.dto.CategoryBorrowRatioItem;
import com.library.dto.HotBookItem;
import com.library.mapper.StatisticsMapper;
import com.library.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据统计业务实现，负责时间范围转换、空周期补零和分类占比计算。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final StatisticsMapper statisticsMapper;

    @Override
    @Transactional(readOnly = true)
    public List<BorrowTrendItem> getBorrowTrend(String period, LocalDate startDate, LocalDate endDate, Integer categoryId) {
        LocalDateTime startTime = startDate.atStartOfDay();
        LocalDateTime endTime = endDate.plusDays(1).atStartOfDay();
        List<BorrowTrendItem> records = statisticsMapper.selectBorrowTrend(period, startTime, endTime, categoryId);

        Map<LocalDate, Long> series = new LinkedHashMap<>();
        LocalDate cursor = periodStart(startDate, period);
        LocalDate lastPeriod = periodStart(endDate, period);
        while (!cursor.isAfter(lastPeriod)) {
            series.put(cursor, 0L);
            cursor = nextPeriod(cursor, period);
        }
        for (BorrowTrendItem record : records) {
            series.put(record.getPeriodStart(), record.getBorrowCount());
        }

        List<BorrowTrendItem> result = new ArrayList<>(series.size());
        series.forEach((date, count) -> result.add(new BorrowTrendItem(date, count)));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryBorrowRatioItem> getCategoryRatio(LocalDate startDate, LocalDate endDate, Integer categoryId) {
        List<CategoryBorrowRatioItem> records = statisticsMapper.selectCategoryRatio(
                startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay(), categoryId);
        long total = records.stream().mapToLong(CategoryBorrowRatioItem::getBorrowCount).sum();
        if (total == 0) {
            return records;
        }

        BigDecimal totalValue = BigDecimal.valueOf(total);
        for (CategoryBorrowRatioItem record : records) {
            BigDecimal ratio = BigDecimal.valueOf(record.getBorrowCount())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(totalValue, 2, RoundingMode.HALF_UP);
            record.setRatio(ratio);
        }
        return records;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HotBookItem> getHotBooks(LocalDate startDate, LocalDate endDate, Integer categoryId, Integer limit) {
        return statisticsMapper.selectHotBooks(
                startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay(), categoryId, limit);
    }

    private LocalDate periodStart(LocalDate date, String period) {
        return switch (period) {
            case "WEEK" -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "MONTH" -> date.withDayOfMonth(1);
            default -> date;
        };
    }

    private LocalDate nextPeriod(LocalDate date, String period) {
        return switch (period) {
            case "WEEK" -> date.plusWeeks(1);
            case "MONTH" -> date.plusMonths(1);
            default -> date.plusDays(1);
        };
    }
}