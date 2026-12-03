package com.library.dto;

import lombok.Data;

import java.util.List;

/**
 * 角色权限分配请求参数，保存该角色拥有的全部功能点编码。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class RolePermissionRequest {
    private List<String> permissionCodes;
}