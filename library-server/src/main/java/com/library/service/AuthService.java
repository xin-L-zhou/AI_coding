package com.library.service;

import com.library.dto.LoginRequest;
import com.library.dto.LoginResponse;
import com.library.dto.UserPermissionContext;

/**
 * 登录认证业务接口，提供密码校验、令牌认证和当前用户查询能力。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface AuthService {

    /**
     * 校验用户账号和原始密码，签发访问令牌并返回权限菜单。
     *
     * @param request 登录账号和密码
     * @return 登录令牌及用户权限信息
     */
    LoginResponse login(LoginRequest request);

    /**
     * 校验访问令牌的有效性并解析用户身份。
     *
     * @param token 请求头携带的访问令牌
     * @return 令牌对应的用户ID
     */
    Integer authenticateToken(String token);

    /**
     * 查询当前用户最新的角色、功能权限和可见菜单。
     *
     * @param currentUserId 当前登录用户ID
     * @return 用户权限上下文
     */
    UserPermissionContext getCurrentUser(Integer currentUserId);
}