package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.PageResult;
import com.library.common.RequirePermission;
import com.library.dto.BookQuery;
import com.library.dto.BookStatusRequest;
import com.library.dto.BookStockRequest;
import com.library.dto.CategoryOption;
import com.library.entity.Book;
import com.library.entity.BookStockRecord;
import com.library.service.BookService;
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
import java.util.Map;

/**
 * 图书管理接口控制器，负责请求参数校验和统一响应。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
@RequirePermission("book:list")
public class BookController {

    private final BookService bookService;

    @GetMapping
    /**
     * 分页查询图书列表。
     * @param query 图书筛选和分页条件
     * @return 图书分页响应
     */
    public ApiResponse<PageResult<Book>> listBooks(BookQuery query) {
        validateQuery(query);
        return ApiResponse.success(bookService.pageBooks(query));
    }

    @GetMapping("/categories")
    /**
     * 查询图书分类选项。
     * @return 分类选项列表
     */
    public ApiResponse<List<CategoryOption>> listCategoryOptions() {
        return ApiResponse.success(bookService.listCategoryOptions());
    }

    @GetMapping("/{id}")
    /**
     * 查询图书详情。
     * @param id 图书ID
     * @return 图书详情响应
     */
    public ApiResponse<Book> getBook(@PathVariable Integer id) {
        validateId(id);
        return ApiResponse.success(bookService.getBookById(id));
    }

    @PostMapping
    @RequirePermission("book:create")
    /**
     * 校验并新增图书。
     * @param book 图书信息
     * @return 新增图书ID
     */
    public ApiResponse<Integer> addBook(@RequestBody Book book) {
        validateBook(book);
        return ApiResponse.success(bookService.addBook(book));
    }

    @PutMapping("/{id}")
    @RequirePermission("book:update")
    /**
     * 修改图书基础信息。
     * @param id 图书ID
     * @param book 图书信息
     * @return 空数据响应
     */
    public ApiResponse<Void> updateBook(@PathVariable Integer id, @RequestBody Book book) {
        validateId(id);
        validateBook(book);
        bookService.updateBook(id, book);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("book:delete")
    /**
     * 删除符合业务约束的图书。
     * @param id 图书ID
     * @return 空数据响应
     */
    public ApiResponse<Void> deleteBook(@PathVariable Integer id) {
        validateId(id);
        bookService.deleteBook(id);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/status")
    @RequirePermission("book:status")
    /**
     * 校验并修改图书上下架状态。
     * @param id 图书ID
     * @param request 状态及下架原因
     * @return 图书ID和最新状态
     */
    public ApiResponse<Map<String, Integer>> updateStatus(
            @PathVariable Integer id, @RequestBody BookStatusRequest request) {
        validateId(id);
        if (request == null || request.getStatus() == null
                || (request.getStatus() != 0 && request.getStatus() != 1)) {
            throw new IllegalArgumentException("图书状态只能为0或1");
        }
        if (request.getStatus() == 0
                && (request.getReason() == null || request.getReason().isBlank())) {
            throw new IllegalArgumentException("下架原因不能为空");
        }
        bookService.updateStatus(id, request);
        return ApiResponse.success(Map.of("id", id, "status", request.getStatus()));
    }

    @PostMapping("/{id}/stock")
    @RequirePermission("book:stock")
    /**
     * 校验库存变动参数并登记库存流水。
     * @param id 图书ID
     * @param request 库存变动参数
     * @return 新增库存流水
     */
    public ApiResponse<BookStockRecord> changeStock(
            @PathVariable Integer id, @RequestBody BookStockRequest request) {
        validateId(id);
        if (request == null || request.getChangeType() == null || request.getChangeType().isBlank()
                || request.getQuantity() == null || request.getReason() == null
                || request.getReason().isBlank()) {
            throw new IllegalArgumentException("变动类型、变动数量和变动原因不能为空");
        }
        if (request.getQuantity() <= 0) {
            throw new IllegalArgumentException("库存变动数量必须大于0");
        }
        return ApiResponse.success(bookService.changeStock(id, request));
    }

    private void validateQuery(BookQuery query) {
        if (query == null || query.getPageNum() == null || query.getPageSize() == null
                || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new IllegalArgumentException("分页参数不正确");
        }
        if (query.getCategoryId() != null && query.getCategoryId() < 1) {
            throw new IllegalArgumentException("分类ID不正确");
        }
        if (query.getStatus() != null && query.getStatus() != 0 && query.getStatus() != 1) {
            throw new IllegalArgumentException("图书状态只能为0或1");
        }
    }

    private void validateId(Integer id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("图书ID不正确");
        }
    }

    private void validateBook(Book book) {
        if (book == null || book.getCategoryId() == null || book.getCategoryId() < 1
                || book.getBookName() == null || book.getBookName().isBlank()
                || book.getAuthor() == null || book.getAuthor().isBlank()) {
            throw new IllegalArgumentException("分类ID、书名和作者不能为空");
        }
    }
}