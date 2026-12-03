package com.library.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 角色实体，包含角色基础信息及列表展示所需的用户数量。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
public class Role {
    private Integer id;
    private String roleCode;
    private String roleName;
    private String description;
    private Integer userCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}