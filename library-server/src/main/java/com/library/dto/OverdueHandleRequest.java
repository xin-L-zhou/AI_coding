package com.library.dto;

import lombok.Data;

/**
 * 逾期处理请求参数，处理方式仅支持归还或续借。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class OverdueHandleRequest {
    private String handleType;
    private Integer renewDays;
    private String remark;
}