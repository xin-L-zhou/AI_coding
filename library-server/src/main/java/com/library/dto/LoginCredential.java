package com.library.dto;

import lombok.Data;

/**
 * 登录凭据，仅在认证服务内部使用，不作为接口响应返回。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class LoginCredential {
    private Integer id;
    private String username;
    private String password;
    private Integer status;
}