package com.library.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内逾期通知记录，保存接收人、通知内容和生成时间。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class OverdueNotification {
    private Long id;
    private Integer borrowId;
    private Integer recipientId;
    private String recipientName;
    private String username;
    private Integer senderId;
    private String bookName;
    private String content;
    private String sendMethod;
    private LocalDateTime notifyTime;
}