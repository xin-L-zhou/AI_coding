package com.library.service.impl;

import com.library.dto.LoginCredential;
import com.library.dto.LoginRequest;
import com.library.dto.LoginResponse;
import com.library.dto.UserPermissionContext;
import com.library.entity.LibraryUser;
import com.library.mapper.UserMapper;
import com.library.service.AuthService;
import com.library.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录认证业务实现类，使用BCrypt校验密码并签发有时效的随机访问令牌。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Duration TOKEN_TTL = Duration.ofHours(8);
    private static final int TOKEN_BYTE_LENGTH = 32;

    private final UserMapper userMapper;
    private final RoleService roleService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, TokenSession> tokenSessions = new ConcurrentHashMap<>();

    @Override
    public LoginResponse login(LoginRequest request) {
        String username = request.getUsername().trim();
        LoginCredential credential = userMapper.selectLoginCredential(username);
        if (credential == null || credential.getPassword() == null
                || !passwordEncoder.matches(request.getPassword(), credential.getPassword())) {
            throw new IllegalArgumentException("学号/工号或密码错误");
        }
        if (credential.getStatus() == null || credential.getStatus() != 1) {
            throw new IllegalArgumentException("当前账号已被冻结或注销，禁止登录");
        }

        String token = createToken(credential.getId());
        UserPermissionContext context = roleService.getCurrentPermissionContext(credential.getId());
        return new LoginResponse(token, TOKEN_TTL.toSeconds(), context);
    }

    @Override
    public Integer authenticateToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        TokenSession session = tokenSessions.get(token);
        if (session == null) {
            return null;
        }
        if (!session.expiresAt().isAfter(Instant.now())) {
            tokenSessions.remove(token);
            return null;
        }

        LibraryUser currentUser = userMapper.selectById(session.userId());
        if (currentUser == null || currentUser.getStatus() == null || currentUser.getStatus() != 1) {
            tokenSessions.remove(token);
            return null;
        }
        return currentUser.getId();
    }

    @Override
    public UserPermissionContext getCurrentUser(Integer currentUserId) {
        return roleService.getCurrentPermissionContext(currentUserId);
    }

    private String createToken(Integer userId) {
        byte[] tokenBytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        tokenSessions.put(token, new TokenSession(userId, Instant.now().plus(TOKEN_TTL)));
        return token;
    }

    private record TokenSession(Integer userId, Instant expiresAt) {
    }
}