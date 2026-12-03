package com.library.dto;

import com.library.entity.LibraryUser;
import lombok.Data;

import java.util.List;

/**
 * 当前用户权限上下文，包含身份信息、功能点编码和可见菜单。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class UserPermissionContext {
    private LibraryUser currentUser;
    private List<String> permissions;
    private List<MenuItem> menus;
}