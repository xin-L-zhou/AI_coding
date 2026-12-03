package com.library.service;

import com.library.common.PageResult;
import com.library.dto.PermissionNode;
import com.library.dto.RolePermissionRequest;
import com.library.dto.RoleQuery;
import com.library.dto.RoleSaveRequest;
import com.library.dto.UserPermissionContext;
import com.library.entity.Role;

import java.util.List;

/**
 * 角色权限业务接口，定义角色维护、权限分配和当前用户权限查询能力。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface RoleService {

    /**
     * 按角色编码或名称分页查询角色。
     *
     * @param query 角色筛选和分页条件
     * @return 角色分页结果
     */
    PageResult<Role> pageRoles(RoleQuery query);

    /**
     * 新增角色并校验角色编码和名称唯一性。
     *
     * @param request 角色保存参数
     */
    void createRole(RoleSaveRequest request);

    /**
     * 修改角色基础信息。
     *
     * @param id 角色ID
     * @param request 角色保存参数
     */
    void updateRole(Integer id, RoleSaveRequest request);

    /**
     * 删除未被用户占用的角色。
     *
     * @param id 角色ID
     */
    void deleteRole(Integer id);

    /**
     * 查询系统完整权限树。
     *
     * @return 权限树节点列表
     */
    List<PermissionNode> getPermissionTree();

    /**
     * 查询角色已分配的功能权限编码。
     *
     * @param roleId 角色ID
     * @return 权限编码列表
     */
    List<String> getRolePermissions(Integer roleId);

    /**
     * 全量保存角色功能权限，先清理旧关系再写入新关系。
     *
     * @param roleId 角色ID
     * @param request 权限编码集合
     */
    void saveRolePermissions(Integer roleId, RolePermissionRequest request);

    /**
     * 查询当前用户的身份、功能权限和可见菜单。
     *
     * @param currentUserId 当前登录用户ID
     * @return 用户权限上下文
     */
    UserPermissionContext getCurrentPermissionContext(Integer currentUserId);
}