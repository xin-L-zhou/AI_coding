package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.PageResult;
import com.library.common.RequirePermission;
import com.library.dto.RoleOption;
import com.library.dto.UserQuery;
import com.library.dto.UserSaveRequest;
import com.library.dto.UserStatusRequest;
import com.library.entity.LibraryUser;
import com.library.enums.UserStatus;
import com.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户管理控制器，负责用户查询、表单和状态请求的参数校验。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@RequirePermission("user:list")
public class UserController {

    private final UserService userService;

    @GetMapping
    /**
     * 分页查询用户列表。
     * @param query 用户筛选和分页条件
     * @return 用户分页响应
     */
    public ApiResponse<PageResult<LibraryUser>> pageUsers(UserQuery query) {
        validateQuery(query);
        return ApiResponse.success(userService.pageUsers(query));
    }

    @GetMapping("/roles")
    /**
     * 查询用户表单可选角色。
     * @return 角色选项列表
     */
    public ApiResponse<List<RoleOption>> listRoles() {
        return ApiResponse.success(userService.listRoles());
    }

    @PostMapping
    @RequirePermission("user:create")
    /**
     * 校验并新增系统用户。
     * @param request 用户保存参数，必须包含初始密码
     * @return 空数据响应
     */
    public ApiResponse<Void> createUser(@RequestBody UserSaveRequest request) {
        validateSaveRequest(request, true);
        userService.createUser(request);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}")
    @RequirePermission("user:update")
    /**
     * 校验并修改用户信息，密码为空时保留原密码。
     * @param id 用户ID
     * @param request 用户保存参数
     * @return 空数据响应
     */
    public ApiResponse<Void> updateUser(@PathVariable Integer id, @RequestBody UserSaveRequest request) {
        validateId(id);
        validateSaveRequest(request, false);
        userService.updateUser(id, request);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("user:delete")
    /**
     * 删除符合业务约束的用户。
     * @param id 用户ID
     * @return 空数据响应
     */
    public ApiResponse<Void> deleteUser(@PathVariable Integer id) {
        validateId(id);
        userService.deleteUser(id);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/status")
    @RequirePermission("user:status")
    /**
     * 校验并修改用户启停状态。
     * @param id 用户ID
     * @param request 用户状态参数
     * @return 空数据响应
     */
    public ApiResponse<Void> updateStatus(@PathVariable Integer id, @RequestBody UserStatusRequest request) {
        validateId(id);
        if (request == null || request.getStatus() == null) {
            throw new IllegalArgumentException("用户状态不能为空");
        }
        UserStatus.fromCode(request.getStatus());
        userService.updateStatus(id, request.getStatus());
        return ApiResponse.success(null);
    }

    private void validateQuery(UserQuery query) {
        if (query == null || query.getPageNum() == null || query.getPageSize() == null
                || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new IllegalArgumentException("分页参数不正确");
        }
        if (query.getStatus() != null) {
            UserStatus.fromCode(query.getStatus());
        }
    }

    private void validateSaveRequest(UserSaveRequest request, boolean creating) {
        if (request == null) {
            throw new IllegalArgumentException("用户参数不能为空");
        }
        if (request.getRoleId() == null || request.getRoleId() < 1) {
            throw new IllegalArgumentException("请选择用户角色");
        }
        if (request.getUsername() == null || request.getUsername().isBlank()
                || request.getUsername().trim().length() > 50) {
            throw new IllegalArgumentException("学号/工号不能为空且不能超过50个字符");
        }
        // 学号和工号统一只接收数字，字段仍使用字符串保存以兼容前导零。
        if (!request.getUsername().trim().matches("[0-9]+")) {
            throw new IllegalArgumentException("学号/工号只能输入数字");
        }
        if (request.getRealName() == null || request.getRealName().isBlank()
                || request.getRealName().trim().length() > 50) {
            throw new IllegalArgumentException("姓名不能为空且不能超过50个字符");
        }
        if (creating && (request.getPassword() == null || request.getPassword().isBlank())) {
            throw new IllegalArgumentException("新增用户密码不能为空");
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()
                && (request.getPassword().length() < 6 || request.getPassword().length() > 50)) {
            throw new IllegalArgumentException("密码长度必须在6到50个字符之间");
        }
        if (request.getGender() != null && !List.of(0, 1, 2).contains(request.getGender())) {
            throw new IllegalArgumentException("性别参数不正确");
        }
        if (request.getPhone() != null && request.getPhone().trim().length() > 20) {
            throw new IllegalArgumentException("手机号不能超过20个字符");
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()
                && (request.getEmail().trim().length() > 100
                || !request.getEmail().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            throw new IllegalArgumentException("邮箱格式不正确");
        }
    }

    private void validateId(Integer id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("用户ID不正确");
        }
    }
}