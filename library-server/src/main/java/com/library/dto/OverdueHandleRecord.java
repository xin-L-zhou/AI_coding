package com.library.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 逾期处理登记结果，保存处理时的逾期快照及借还操作结果。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class OverdueHandleRecord {
    private Long id;
    private Integer borrowId;
    private Integer operatorId;
    private String handleType;
    private Integer overdueDays;
    private String remark;
    private LocalDateTime handleTime;
    private LocalDateTime originalDueTime;
    private LocalDateTime newDueTime;
    private LocalDateTime returnTime;
}