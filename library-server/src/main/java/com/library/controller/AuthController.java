package com.library.controller;

import com.library.common.ApiResponse;
import com.library.common.AuthTokenInterceptor;
import com.library.dto.LoginRequest;
import com.library.dto.LoginResponse;
import com.library.dto.UserPermissionContext;
import com.library.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录认证控制器，负责登录参数校验和当前登录用户查询。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    /**
     * 校验登录参数并完成认证。
     * @param request 登录账号和原始密码
     * @return 访问令牌及权限信息
     */
    public ApiResponse<LoginResponse> login(@RequestBody LoginRequest request) {
        if (request == null || request.getUsername() == null || request.getUsername().isBlank()
                || request.getUsername().trim().length() > 50) {
            throw new IllegalArgumentException("请输入正确的学号/工号");
        }
        // 登录账号与学号工号规则保持一致，仅允许数字。
        if (!request.getUsername().trim().matches("[0-9]+")) {
            throw new IllegalArgumentException("学号/工号只能输入数字");
        }
        if (request.getPassword() == null || request.getPassword().isEmpty()
                || request.getPassword().length() > 100) {
            throw new IllegalArgumentException("请输入正确的密码");
        }
        return ApiResponse.success(authService.login(request));
    }

    @GetMapping("/me")
    /**
     * 获取当前登录用户的身份和权限。
     * @param currentUserId 当前登录用户ID
     * @return 用户权限上下文
     */
    public ApiResponse<UserPermissionContext> getCurrentUser(
            @RequestAttribute(AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE) Integer currentUserId) {
        return ApiResponse.success(authService.getCurrentUser(currentUserId));
    }
}