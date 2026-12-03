package com.library.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 逾期清单展示对象，携带实时逾期信息或处理时保存的历史快照。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class OverdueItem {
    private Integer borrowId;
    private Integer userId;
    private String readerName;
    private String username;
    private Integer bookId;
    private String bookName;
    private String isbn;
    private LocalDateTime borrowTime;
    private LocalDateTime dueTime;
    private LocalDateTime returnTime;
    private Integer overdueDays;
    private String processStatus;
    private String handleType;
    private String handleRemark;
    private LocalDateTime handleTime;
    private Boolean notified;
    private LocalDateTime notificationTime;
}