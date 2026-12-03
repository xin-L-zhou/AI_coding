package com.library.dto;

import com.library.entity.Book;
import com.library.entity.LibraryUser;
import lombok.Data;

import java.util.List;

/**
 * 借阅工作台上下文，返回当前身份、借阅额度及可选择的读者和图书。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class BorrowContext {
    private LibraryUser currentUser;
    private String roleType;
    private Integer currentBorrowCount;
    private Integer maxBorrowCount;
    private Integer defaultBorrowDays;
    private Integer maxRenewCount;
    private Integer maxRenewDays;
    private List<ReaderOption> readers;
    private List<Book> availableBooks;
}