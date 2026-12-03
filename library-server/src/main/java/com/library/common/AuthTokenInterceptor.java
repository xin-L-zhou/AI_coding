package com.library.common;

import com.library.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Token认证拦截器，校验除登录外所有业务接口的访问令牌。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Component
@RequiredArgsConstructor
public class AuthTokenInterceptor implements HandlerInterceptor {

    /** 请求属性中保存当前登录用户ID的键名。 */
    public static final String CURRENT_USER_ID_ATTRIBUTE = "authenticatedUserId";
    /** HTTP认证头的Bearer方案前缀。 */
    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;

    @Override
    /**
     * 从Bearer令牌识别用户，并将用户ID写入请求属性。
     * @param request 当前HTTP请求
     * @param response 当前HTTP响应
     * @param handler 请求处理器
     * @return 认证或预检请求放行时返回true，否则返回false
     * @throws IOException 写入未认证响应时可能抛出
     */
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        String token = authorization != null && authorization.startsWith(BEARER_PREFIX)
                ? authorization.substring(BEARER_PREFIX.length()).trim() : null;
        Integer currentUserId = authService.authenticateToken(token);
        if (currentUserId == null) {
            writeUnauthorized(response);
            return false;
        }

        request.setAttribute(CURRENT_USER_ID_ATTRIBUTE, currentUserId);
        return true;
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"code\":401,\"msg\":\"未登录或登录已过期\",\"data\":null}");
    }
}