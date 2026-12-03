package com.library.dto;

import lombok.Data;

/**
 * 角色下拉选项，用户维护阶段直接使用角色ID关联。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class RoleOption {
    private Integer id;
    private String roleName;
    private String roleCode;
}