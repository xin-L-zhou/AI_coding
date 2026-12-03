package com.library.dto;

import lombok.Data;

/**
 * 用户状态修改请求参数，用于冻结、解冻和注销操作。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class UserStatusRequest {
    private Integer status;
}