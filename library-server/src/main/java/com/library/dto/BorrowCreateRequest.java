package com.library.dto;

import lombok.Data;

/**
 * 借出登记请求参数，借期为空时使用默认三十天。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class BorrowCreateRequest {
    private Integer userId;
    private Integer bookId;
    private Integer borrowDays;
    private String remark;
}