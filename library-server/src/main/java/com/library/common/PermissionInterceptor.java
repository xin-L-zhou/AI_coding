package com.library.common;

import com.library.entity.LibraryUser;
import com.library.mapper.RoleMapper;
import com.library.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 接口权限拦截器，根据当前登录用户的角色权限执行访问控制。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Component
@RequiredArgsConstructor
public class PermissionInterceptor implements HandlerInterceptor {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    @Override
    /**
     * 读取方法或类上的权限要求，并校验当前用户角色权限。
     * @param request 当前HTTP请求
     * @param response 当前HTTP响应
     * @param handler 请求处理器
     * @return 无权限要求或校验通过时返回true，否则返回false
     * @throws IOException 写入无权限响应时可能抛出
     */
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequirePermission requirePermission = handlerMethod.getMethodAnnotation(RequirePermission.class);
        if (requirePermission == null) {
            requirePermission = handlerMethod.getBeanType().getAnnotation(RequirePermission.class);
        }
        if (requirePermission == null) {
            return true;
        }

        Integer currentUserId = (Integer) request.getAttribute(
                AuthTokenInterceptor.CURRENT_USER_ID_ATTRIBUTE);
        LibraryUser currentUser = currentUserId == null ? null : userMapper.selectById(currentUserId);
        if (currentUser == null || !roleMapper.selectPermissionCodes(currentUser.getRoleId())
                .contains(requirePermission.value())) {
            writeForbidden(response);
            return false;
        }
        return true;
    }

    private void writeForbidden(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"code\":403,\"msg\":\"当前角色无此操作权限\",\"data\":null}");
    }
}