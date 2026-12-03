package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.AuthTokenInterceptor;
import com.library.common.PageResult;
import com.library.common.RequirePermission;
import com.library.dto.PermissionNode;
import com.library.dto.RolePermissionRequest;
import com.library.dto.RoleQuery;
import com.library.dto.RoleSaveRequest;
import com.library.dto.UserPermissionContext;
import com.library.entity.Role;
import com.library.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色权限控制器，负责角色、权限分配及当前身份请求的参数校验。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @RequirePermission("role:list")
    /**
     * 分页查询角色列表。
     * @param query 角色筛选和分页条件
     * @return 角色分页响应
     */
    public ApiResponse<PageResult<Role>> pageRoles(RoleQuery query) {
        if (query == null || query.getPageNum() == null || query.getPageSize() == null
                || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new IllegalArgumentException("分页参数不正确");
        }
        return ApiResponse.success(roleService.pageRoles(query));
    }

    @PostMapping
    @RequirePermission("role:create")
    /**
     * 校验并新增角色。
     * @param request 角色保存参数
     * @return 空数据响应
     */
    public ApiResponse<Void> createRole(@RequestBody RoleSaveRequest request) {
        validateSaveRequest(request);
        roleService.createRole(request);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}")
    @RequirePermission("role:update")
    /**
     * 校验并修改角色基础信息。
     * @param id 角色ID
     * @param request 角色保存参数
     * @return 空数据响应
     */
    public ApiResponse<Void> updateRole(@PathVariable Integer id,
                                        @RequestBody RoleSaveRequest request) {
        validateId(id, "角色ID不正确");
        validateSaveRequest(request);
        roleService.updateRole(id, request);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("role:delete")
    /**
     * 删除未被用户占用的角色。
     * @param id 角色ID
     * @return 空数据响应
     */
    public ApiResponse<Void> deleteRole(@PathVariable Integer id) {
        validateId(id, "角色ID不正确");
        roleService.deleteRole(id);
        return ApiResponse.success(null);
    }

    @GetMapping("/permission-tree")
    @RequirePermission("role:permission")
    /**
     * 查询按模块组织的权限树。
     * @return 权限树列表
     */
    public ApiResponse<List<PermissionNode>> getPermissionTree() {
        return ApiResponse.success(roleService.getPermissionTree());
    }

    @GetMapping("/{id}/permissions")
    @RequirePermission("role:permission")
    /**
     * 查询角色已分配的权限编码。
     * @param id 角色ID
     * @return 权限编码列表
     */
    public ApiResponse<List<String>> getRolePermissions(@PathVariable Integer id) {
        validateId(id, "角色ID不正确");
        return ApiResponse.success(roleService.getRolePermissions(id));
    }

    @PutMapping("/{id}/permissions")
    @RequirePermission("role:permission")
    /**
     * 校验权限编码并覆盖保存角色权限。
     * @param id 角色ID
     * @param request 权限编码列表
     * @return 空数据响应
     */
    public ApiResponse<Void> saveRolePermissions(@PathVariable Integer id,
                                                 @RequestBody RolePermissionRequest request) {
        validateId(id, "角色ID不正确");
        if (request == null || request.getPermissionCodes() == null) {
            throw new IllegalArgumentException("权限编码列表不能为空");
        }
        int supportedPermissionCount = roleService.getPermissionTree().stream()
                .mapToInt(module -> module.getChildren().size()).sum();
        if (request.getPermissionCodes().size() > supportedPermissionCount) {
            throw new IllegalArgumentException("权限编码数量不能超过 " + supportedPermissionCount + " 个");
        }
        for (String permissionCode : request.getPermissionCodes()) {
            if (permissionCode == null || permissionCode.isBlank() || permissionCode.length() > 64) {
                throw new IllegalArgumentException("权限编码格式不正确");
            }
        }
        roleService.saveRolePermissions(id, request);
        return ApiResponse.success(null);
    }

    @GetMapping("/current-permissions")
    /**
     * 获取当前用户最新权限上下文。
     * @param currentUserId 当前登录用户ID
     * @return 用户权限上下文
     */
    public ApiResponse<UserPermissionContext> getCurrentPermissions(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId) {
        return ApiResponse.success(roleService.getCurrentPermissionContext(currentUserId));
    }

    private void validateSaveRequest(RoleSaveRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("角色参数不能为空");
        }
        if (request.getRoleCode() == null || request.getRoleCode().isBlank()
                || !request.getRoleCode().trim().matches("[A-Za-z][A-Za-z0-9_]{1,49}")) {
            throw new IllegalArgumentException("角色编码须以字母开头，仅包含字母、数字、下划线且长度为2到50位");
        }
        if (request.getRoleName() == null || request.getRoleName().isBlank()
                || request.getRoleName().trim().length() > 50) {
            throw new IllegalArgumentException("角色名称不能为空且不能超过50个字符");
        }
        if (request.getDescription() != null && request.getDescription().trim().length() > 255) {
            throw new IllegalArgumentException("角色说明不能超过255个字符");
        }
    }

    private void validateId(Integer id, String message) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException(message);
        }
    }
}