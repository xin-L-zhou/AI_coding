package com.library.dto;

import lombok.Data;

/**
 * 用户新增和修改请求参数，修改时密码为空表示保持原密码。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class UserSaveRequest {
    private Integer roleId;
    private String username;
    private String password;
    private String realName;
    private Integer gender;
    private String phone;
    private String email;
}