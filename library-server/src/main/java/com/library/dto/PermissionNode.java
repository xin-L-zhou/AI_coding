package com.library.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 权限树节点，父节点表示业务模块，子节点表示具体功能点。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PermissionNode {
    private String code;
    private String name;
    private List<PermissionNode> children;
}