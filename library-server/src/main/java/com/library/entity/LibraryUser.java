package com.library.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 图书馆用户实体，包含用户列表、表单展示及角色信息，不返回登录密码。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class LibraryUser {
    private Integer id;
    private Integer roleId;
    private String username;
    private String realName;
    private Integer gender;
    private String phone;
    private String email;
    private Integer status;
    private String roleCode;
    private String roleName;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}