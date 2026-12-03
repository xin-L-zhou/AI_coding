package com.library.dto;

import lombok.Data;

/**
 * 图书上下架请求参数。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class BookStatusRequest {

    private Integer status;
    private String reason;
}