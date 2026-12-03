package com.library.dto;

import lombok.Data;

/**
 * 登录请求参数，仅用于接收学号/工号和原始密码。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class LoginRequest {
    private String username;
    private String password;
}