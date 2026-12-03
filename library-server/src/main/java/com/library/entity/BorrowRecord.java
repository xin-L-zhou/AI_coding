package com.library.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 借阅记录实体，对应 borrow 表并携带列表展示及实时逾期信息。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class BorrowRecord {
    private Integer id;
    private Integer bookId;
    private Integer userId;
    private LocalDateTime borrowTime;
    private LocalDateTime dueTime;
    private LocalDateTime returnTime;
    private Integer renewCount;
    private String status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private String bookName;
    private String isbn;
    private String readerName;
    private String username;
    private Integer overdueDays;
    private Boolean overdue;
}