package com.library.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 图书库存流水实体，对应 book_stock_record 表。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class BookStockRecord {

    private Long id;
    private Integer bookId;
    private String changeType;
    private Integer quantity;
    private Integer beforeTotalQuantity;
    private Integer afterTotalQuantity;
    private Integer beforeAvailableQuantity;
    private Integer afterAvailableQuantity;
    private String reason;
    private Integer operatorId;
    private String operatorName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime operateTime;
}