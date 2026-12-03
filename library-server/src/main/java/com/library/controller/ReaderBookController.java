package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.PageResult;
import com.library.common.RequirePermission;
import com.library.dto.BookQuery;
import com.library.entity.Book;
import com.library.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 读者图书检索控制器，只允许查询已上架图书。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/reader/books")
@RequiredArgsConstructor
@RequirePermission("book:list")
public class ReaderBookController {

    private final BookService bookService;

    @GetMapping
    /**
     * 分页检索已上架图书，强制覆盖请求中的状态条件。
     * @param query 图书筛选和分页条件
     * @return 已上架图书分页响应
     */
    public ApiResponse<PageResult<Book>> listBooks(BookQuery query) {
        if (query == null || query.getPageNum() == null || query.getPageSize() == null
                || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new IllegalArgumentException("分页参数不正确");
        }
        if (query.getCategoryId() != null && query.getCategoryId() < 1) {
            throw new IllegalArgumentException("分类ID不正确");
        }
        query.setStatus(1);
        return ApiResponse.success(bookService.pageBooks(query));
    }
}