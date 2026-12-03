package com.library.dto;

import lombok.Data;

/**
 * 图书分页查询参数，承载组合筛选条件和分页信息。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class BookQuery {

    private String bookName;
    private String author;
    private String isbn;
    private Integer categoryId;
    private Integer status;
    private Integer pageNum = 1;
    private Integer pageSize = 10;

    public long getOffset() {
        return (long) (pageNum - 1) * pageSize;
    }
}