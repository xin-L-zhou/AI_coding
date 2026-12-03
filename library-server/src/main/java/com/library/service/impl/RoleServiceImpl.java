package com.library.service.impl;

import com.library.common.PageResult;
import com.library.dto.MenuItem;
import com.library.dto.PermissionNode;
import com.library.dto.RolePermissionRequest;
import com.library.dto.RoleQuery;
import com.library.dto.RoleSaveRequest;
import com.library.dto.UserPermissionContext;
import com.library.entity.LibraryUser;
import com.library.entity.Role;
import com.library.mapper.RoleMapper;
import com.library.mapper.UserMapper;
import com.library.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 角色权限业务实现类，处理角色唯一性、删除占用校验和权限点分配。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private static final List<MenuItem> ALL_MENUS = List.of(
            new MenuItem("首页", "/", "home:view"),
            new MenuItem("图书管理", "/books", "book:list"),
            new MenuItem("分类管理", "/categories", "category:list"),
            new MenuItem("借阅管理", "/borrows", "borrow:list"),
            new MenuItem("用户管理", "/users", "user:list"),
            new MenuItem("角色权限", "/roles", "role:list"),
            new MenuItem("数据统计", "/statistics", "statistics:view"),
            new MenuItem("逾期管理", "/overdues", "overdue:list")
    );

    private final RoleMapper roleMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<Role> pageRoles(RoleQuery query) {
        query.setRoleCode(trimToNull(query.getRoleCode()));
        query.setRoleName(trimToNull(query.getRoleName()));
        long total = roleMapper.countRoles(query);
        List<Role> roles = roleMapper.selectPage(query);
        return new PageResult<>(roles, total, query.getPageNum(), query.getPageSize());
    }

    @Override
    public void createRole(RoleSaveRequest request) {
        normalizeRequest(request);
        validateUnique(request, null);
        Role role = new Role();
        role.setRoleCode(request.getRoleCode());
        role.setRoleName(request.getRoleName());
        role.setDescription(request.getDescription());
        if (roleMapper.insertRole(role) != 1) {
            throw new IllegalArgumentException("角色新增失败，请刷新后重试");
        }
    }

    @Override
    public void updateRole(Integer id, RoleSaveRequest request) {
        getRole(id);
        normalizeRequest(request);
        validateUnique(request, id);
        if (roleMapper.updateRole(id, request) != 1) {
            throw new IllegalArgumentException("角色修改失败，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void deleteRole(Integer id) {
        getRoleForUpdate(id);
        int userCount = roleMapper.countUsersByRoleId(id);
        if (userCount > 0) {
            throw new IllegalArgumentException("该角色下仍有" + userCount + "个用户，不允许删除");
        }
        if (roleMapper.deleteById(id) != 1) {
            throw new IllegalArgumentException("角色删除失败，请刷新后重试");
        }
    }

    @Override
    public List<PermissionNode> getPermissionTree() {
        return List.of(
                module("home", "首页", permission("home:view", "查看首页")),
                module("book", "图书管理",
                        permission("book:list", "图书查询"),
                        permission("book:create", "新增图书"),
                        permission("book:update", "修改图书"),
                        permission("book:delete", "删除图书"),
                        permission("book:status", "图书上下架"),
                        permission("book:stock", "库存变动")),
                module("category", "分类管理",
                        permission("category:list", "分类查询"),
                        permission("category:create", "新增分类"),
                        permission("category:update", "修改分类"),
                        permission("category:delete", "删除分类")),
                module("borrow", "借阅管理",
                        permission("borrow:list", "借阅记录查询"),
                        permission("borrow:view-all", "查看全部借阅"),
                        permission("borrow:create", "借出办理"),
                        permission("borrow:return", "归还办理"),
                        permission("borrow:renew", "续借办理")),
                module("user", "用户管理",
                        permission("user:list", "用户查询"),
                        permission("user:create", "新增用户"),
                        permission("user:update", "修改用户"),
                        permission("user:delete", "删除用户"),
                        permission("user:status", "用户状态管理")),
                module("role", "角色权限",
                        permission("role:list", "角色查询"),
                        permission("role:create", "新增角色"),
                        permission("role:update", "修改角色"),
                        permission("role:delete", "删除角色"),
                        permission("role:permission", "分配权限")),
                module("statistics", "数据统计",
                        permission("statistics:view", "查看数据统计")),
                module("overdue", "逾期管理",
                        permission("overdue:list", "逾期清单与通知查询"),
                        permission("overdue:handle", "逾期归还与续借处理"),
                        permission("overdue:notify", "生成站内逾期通知"))
        );
    }

    @Override
    public List<String> getRolePermissions(Integer roleId) {
        getRole(roleId);
        return roleMapper.selectPermissionCodes(roleId);
    }

    @Override
    @Transactional
    public void saveRolePermissions(Integer roleId, RolePermissionRequest request) {
        getRoleForUpdate(roleId);
        Set<String> permissionCodes = new LinkedHashSet<>(request.getPermissionCodes());
        Set<String> supportedCodes = getSupportedPermissionCodes();
        for (String permissionCode : permissionCodes) {
            if (!supportedCodes.contains(permissionCode)) {
                throw new IllegalArgumentException("权限编码不存在：" + permissionCode);
            }
        }
        roleMapper.deletePermissionsByRoleId(roleId);
        if (!permissionCodes.isEmpty()) {
            roleMapper.insertPermissions(roleId, new ArrayList<>(permissionCodes));
        }
    }

    @Override
    public UserPermissionContext getCurrentPermissionContext(Integer currentUserId) {
        LibraryUser currentUser = userMapper.selectById(currentUserId);
        if (currentUser == null) {
            throw new IllegalArgumentException("当前用户不存在，请检查用户ID");
        }
        if (currentUser.getStatus() == null || currentUser.getStatus() != 1) {
            throw new IllegalArgumentException("当前用户已被冻结或注销，不能进入系统");
        }

        List<String> permissions = roleMapper.selectPermissionCodes(currentUser.getRoleId());
        Set<String> permissionSet = new HashSet<>(permissions);
        List<MenuItem> menus = ALL_MENUS.stream()
                .filter(menu -> permissionSet.contains(menu.getPermissionCode()))
                .toList();

        UserPermissionContext context = new UserPermissionContext();
        context.setCurrentUser(currentUser);
        context.setPermissions(permissions);
        context.setMenus(menus);
        return context;
    }

    private Role getRole(Integer id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        return role;
    }

    private Role getRoleForUpdate(Integer id) {
        Role role = roleMapper.selectByIdForUpdate(id);
        if (role == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        return role;
    }

    private void validateUnique(RoleSaveRequest request, Integer excludeId) {
        if (roleMapper.countByRoleCode(request.getRoleCode(), excludeId) > 0) {
            throw new IllegalArgumentException("角色编码已存在");
        }
        if (roleMapper.countByRoleName(request.getRoleName(), excludeId) > 0) {
            throw new IllegalArgumentException("角色名称已存在");
        }
    }

    private void normalizeRequest(RoleSaveRequest request) {
        request.setRoleCode(request.getRoleCode().trim().toUpperCase(Locale.ROOT));
        request.setRoleName(request.getRoleName().trim());
        request.setDescription(trimToNull(request.getDescription()));
    }

    private Set<String> getSupportedPermissionCodes() {
        Set<String> codes = new HashSet<>();
        for (PermissionNode module : getPermissionTree()) {
            for (PermissionNode permission : module.getChildren()) {
                codes.add(permission.getCode());
            }
        }
        return codes;
    }

    private PermissionNode module(String code, String name, PermissionNode... permissions) {
        return new PermissionNode(code, name, List.of(permissions));
    }

    private PermissionNode permission(String code, String name) {
        return new PermissionNode(code, name, List.of());
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}