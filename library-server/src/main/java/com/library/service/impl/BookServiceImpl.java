package com.library.service.impl;

import com.library.common.PageResult;
import com.library.dto.BookQuery;
import com.library.dto.BookStatusRequest;
import com.library.dto.BookStockRequest;
import com.library.dto.CategoryOption;
import com.library.entity.Book;
import com.library.entity.BookStockRecord;
import com.library.mapper.BookMapper;
import com.library.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * 图书业务实现类，处理图书维护、上下架和库存流水。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private static final String DEFAULT_OPERATOR_NAME = "系统管理员";

    private final BookMapper bookMapper;

    @Override
    public PageResult<Book> pageBooks(BookQuery query) {
        normalizeQuery(query);
        long total = bookMapper.countBooks(query);
        List<Book> books = bookMapper.selectPage(query);
        return new PageResult<>(books, total, query.getPageNum(), query.getPageSize());
    }

    @Override
    public List<CategoryOption> listCategoryOptions() {
        return bookMapper.selectCategoryOptions();
    }

    @Override
    public Book getBookById(Integer id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new IllegalArgumentException("图书不存在");
        }
        return book;
    }

    @Override
    public Integer addBook(Book book) {
        normalizeBook(book);
        validateCategory(book.getCategoryId());
        validateIsbn(book.getIsbn(), null);
        validatePrice(book);

        int totalQuantity = book.getTotalQuantity() == null ? 0 : book.getTotalQuantity();
        int availableQuantity = book.getAvailableQuantity() == null
                ? totalQuantity : book.getAvailableQuantity();
        int status = book.getStatus() == null ? 1 : book.getStatus();
        validateStock(totalQuantity, availableQuantity);
        validateStatus(status);

        book.setId(null);
        book.setTotalQuantity(totalQuantity);
        book.setAvailableQuantity(availableQuantity);
        book.setStatus(status);
        book.setCreateTime(null);
        book.setUpdateTime(null);
        bookMapper.insert(book);
        return book.getId();
    }

    @Override
    public void updateBook(Integer id, Book book) {
        getBookById(id);
        normalizeBook(book);
        validateCategory(book.getCategoryId());
        validateIsbn(book.getIsbn(), id);
        validatePrice(book);

        book.setId(id);
        bookMapper.update(book);
    }

    @Override
    @Transactional
    public void deleteBook(Integer id) {
        getBookById(id);
        if (bookMapper.countUnreturnedByBookId(id) > 0) {
            throw new IllegalArgumentException("该书存在未归还借阅，不允许删除");
        }
        if (bookMapper.countBorrowHistoryByBookId(id) > 0) {
            throw new IllegalArgumentException("该书存在历史借阅记录，不允许删除");
        }
        if (bookMapper.countStockRecordsByBookId(id) > 0) {
            throw new IllegalArgumentException("该书存在库存流水，不允许删除");
        }
        bookMapper.deleteById(id);
    }

    @Override
    public void updateStatus(Integer id, BookStatusRequest request) {
        getBookById(id);
        bookMapper.updateStatus(id, request.getStatus());
    }

    @Override
    @Transactional
    public BookStockRecord changeStock(Integer id, BookStockRequest request) {
        Book book = bookMapper.selectByIdForUpdate(id);
        if (book == null) {
            throw new IllegalArgumentException("图书不存在");
        }

        String changeType = request.getChangeType().trim().toUpperCase(Locale.ROOT);
        if (!changeType.equals("INBOUND") && !changeType.equals("OUTBOUND")
                && !changeType.equals("DAMAGE")) {
            throw new IllegalArgumentException("库存变动类型不正确");
        }

        int quantity = request.getQuantity();
        int beforeTotal = book.getTotalQuantity();
        int beforeAvailable = book.getAvailableQuantity();
        long totalAfterChange = changeType.equals("INBOUND")
                ? (long) beforeTotal + quantity : (long) beforeTotal - quantity;
        long availableAfterChange = changeType.equals("INBOUND")
                ? (long) beforeAvailable + quantity : (long) beforeAvailable - quantity;

        if (totalAfterChange > Integer.MAX_VALUE || availableAfterChange > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("库存数量超出允许范围");
        }
        if (totalAfterChange < 0 || availableAfterChange < 0
                || availableAfterChange > totalAfterChange) {
            throw new IllegalArgumentException("可借库存不足，不能完成本次库存变动");
        }

        int afterTotal = (int) totalAfterChange;
        int afterAvailable = (int) availableAfterChange;
        bookMapper.updateStock(id, afterTotal, afterAvailable);

        BookStockRecord record = new BookStockRecord();
        record.setBookId(id);
        record.setChangeType(changeType);
        record.setQuantity(quantity);
        record.setBeforeTotalQuantity(beforeTotal);
        record.setAfterTotalQuantity(afterTotal);
        record.setBeforeAvailableQuantity(beforeAvailable);
        record.setAfterAvailableQuantity(afterAvailable);
        record.setReason(request.getReason().trim());
        record.setOperatorId(null);
        record.setOperatorName(DEFAULT_OPERATOR_NAME);
        record.setOperateTime(LocalDateTime.now());
        bookMapper.insertStockRecord(record);
        return record;
    }

    private void normalizeQuery(BookQuery query) {
        query.setBookName(trimToNull(query.getBookName()));
        query.setAuthor(trimToNull(query.getAuthor()));
        query.setIsbn(trimToNull(query.getIsbn()));
    }

    private void normalizeBook(Book book) {
        book.setBookName(book.getBookName().trim());
        book.setAuthor(book.getAuthor().trim());
        book.setIsbn(trimToNull(book.getIsbn()));
        book.setPublisher(trimToNull(book.getPublisher()));
        book.setLocation(trimToNull(book.getLocation()));
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void validateCategory(Integer categoryId) {
        if (bookMapper.countCategoryById(categoryId) == 0) {
            throw new IllegalArgumentException("所选分类不存在");
        }
    }

    private void validateIsbn(String isbn, Integer excludeId) {
        if (isbn != null && bookMapper.countByIsbn(isbn, excludeId) > 0) {
            throw new IllegalArgumentException("ISBN已存在");
        }
    }

    private void validatePrice(Book book) {
        if (book.getPrice() != null && book.getPrice().signum() < 0) {
            throw new IllegalArgumentException("图书价格不能为负数");
        }
    }

    private void validateStock(int totalQuantity, int availableQuantity) {
        if (totalQuantity < 0 || availableQuantity < 0 || availableQuantity > totalQuantity) {
            throw new IllegalArgumentException("库存数量必须大于等于0，且可借库存不能大于总库存");
        }
    }

    private void validateStatus(int status) {
        if (status != 0 && status != 1) {
            throw new IllegalArgumentException("图书状态只能为0或1");
        }
    }
}