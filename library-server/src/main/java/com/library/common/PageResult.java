package com.library.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 通用分页结果，封装当前页数据及分页信息。
 *
 * @param <T> 当前页记录类型
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    private List<T> list;

    private long total;

    private int pageNum;

    private int pageSize;
}