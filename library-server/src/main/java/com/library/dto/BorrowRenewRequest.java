package com.library.dto;

import lombok.Data;

/**
 * 续借请求参数，续借天数为空时默认顺延七天。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class BorrowRenewRequest {
    private Integer renewDays;
}