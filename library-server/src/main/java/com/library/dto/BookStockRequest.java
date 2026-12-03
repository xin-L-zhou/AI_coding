package com.library.dto;

import lombok.Data;

/**
 * 图书库存变动请求参数。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class BookStockRequest {

    private String changeType;
    private Integer quantity;
    private String reason;
}