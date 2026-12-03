package com.library.service;

import com.library.common.PageResult;
import com.library.dto.BookQuery;
import com.library.dto.BookStatusRequest;
import com.library.dto.BookStockRequest;
import com.library.dto.CategoryOption;
import com.library.entity.Book;
import com.library.entity.BookStockRecord;

import java.util.List;

/**
 * 图书业务接口。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface BookService {

    /**
     * 按组合条件分页查询图书。
     *
     * @param query 图书筛选和分页条件
     * @return 图书分页结果
     */
    PageResult<Book> pageBooks(BookQuery query);

    /**
     * 查询图书表单和筛选器使用的分类选项。
     *
     * @return 分类选项列表
     */
    List<CategoryOption> listCategoryOptions();

    /**
     * 查询单本图书详情。
     *
     * @param id 图书ID
     * @return 图书实体
     */
    Book getBookById(Integer id);

    /**
     * 新增图书并初始化可借库存。
     *
     * @param book 图书信息
     * @return 新增图书ID
     */
    Integer addBook(Book book);

    /**
     * 修改图书基础信息。
     *
     * @param id 图书ID
     * @param book 图书信息
     */
    void updateBook(Integer id, Book book);

    /**
     * 删除符合业务约束的图书。
     *
     * @param id 图书ID
     */
    void deleteBook(Integer id);

    /**
     * 修改图书上下架状态。
     *
     * @param id 图书ID
     * @param request 状态修改参数
     */
    void updateStatus(Integer id, BookStatusRequest request);

    /**
     * 调整总库存和可借库存，并记录库存流水。
     *
     * @param id 图书ID
     * @param request 库存变动参数
     * @return 库存变动流水
     */
    BookStockRecord changeStock(Integer id, BookStockRequest request);
}