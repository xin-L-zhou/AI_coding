package com.library.dto;

import com.library.entity.LibraryUser;
import lombok.Data;

import java.util.List;

/**
 * 登录响应，返回访问令牌、当前用户身份角色及可见权限菜单。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class LoginResponse {
    private String token;
    private String tokenType;
    private long expiresIn;
    private LibraryUser currentUser;
    private List<String> permissions;
    private List<MenuItem> menus;

    public LoginResponse(String token, long expiresIn, UserPermissionContext context) {
        this.token = token;
        this.tokenType = "Bearer";
        this.expiresIn = expiresIn;
        this.currentUser = context.getCurrentUser();
        this.permissions = context.getPermissions();
        this.menus = context.getMenus();
    }
}