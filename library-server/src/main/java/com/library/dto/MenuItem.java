package com.library.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 当前用户可见菜单项，由角色权限过滤生成。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MenuItem {
    private String title;
    private String path;
    private String permissionCode;
}