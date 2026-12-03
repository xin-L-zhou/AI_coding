package com.library.common;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置类，统一注册Token认证和角色权限拦截器。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthTokenInterceptor authTokenInterceptor;
    private final PermissionInterceptor permissionInterceptor;

    @Override
    /**
     * 按先认证、后鉴权的顺序注册业务接口拦截器。
     * @param registry MVC拦截器注册表
     */
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authTokenInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/login")
                .order(0);
        registry.addInterceptor(permissionInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/login")
                .order(1);
    }
}