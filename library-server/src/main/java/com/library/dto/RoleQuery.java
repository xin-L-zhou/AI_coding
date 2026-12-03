package com.library.dto;

import lombok.Data;

/**
 * 角色分页查询参数，支持角色编码和角色名称模糊筛选。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
public class RoleQuery {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String roleCode;
    private String roleName;

    public int getOffset() {
        return (pageNum - 1) * pageSize;
    }
}