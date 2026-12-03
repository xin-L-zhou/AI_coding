package com.library.dto;

import lombok.Data;

/**
 * 角色新增和修改请求参数。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class RoleSaveRequest {
    private String roleCode;
    private String roleName;
    private String description;
}