package com.library.service.impl;

import com.library.common.PageResult;
import com.library.dto.RoleOption;
import com.library.dto.UserQuery;
import com.library.dto.UserSaveRequest;
import com.library.entity.LibraryUser;
import com.library.enums.UserStatus;
import com.library.mapper.UserMapper;
import com.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户管理业务实现类，处理用户维护、密码加密、删除约束和状态流转。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private final UserMapper userMapper;

    @Override
    public PageResult<LibraryUser> pageUsers(UserQuery query) {
        query.setRealName(trimToNull(query.getRealName()));
        query.setUsername(trimToNull(query.getUsername()));
        query.setPhone(trimToNull(query.getPhone()));
        long total = userMapper.countUsers(query);
        List<LibraryUser> users = userMapper.selectPage(query);
        return new PageResult<>(users, total, query.getPageNum(), query.getPageSize());
    }

    @Override
    public List<RoleOption> listRoles() {
        return userMapper.selectRoles();
    }

    @Override
    public void createUser(UserSaveRequest request) {
        normalizeRequest(request);
        validateRole(request.getRoleId());
        validateUsername(request.getUsername(), null);
        userMapper.insertUser(request, PASSWORD_ENCODER.encode(request.getPassword()));
    }

    @Override
    public void updateUser(Integer id, UserSaveRequest request) {
        getUser(id);
        normalizeRequest(request);
        validateRole(request.getRoleId());
        validateUsername(request.getUsername(), id);
        String encodedPassword = request.getPassword() == null || request.getPassword().isBlank()
                ? null : PASSWORD_ENCODER.encode(request.getPassword());
        if (userMapper.updateUser(id, request, encodedPassword) != 1) {
            throw new IllegalArgumentException("用户修改失败，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void deleteUser(Integer id) {
        getUserForUpdate(id);
        if (userMapper.countUnreturnedByUserId(id) > 0) {
            throw new IllegalArgumentException("该用户存在未归还借阅，不允许删除");
        }
        if (userMapper.countBorrowHistoryByUserId(id) > 0) {
            throw new IllegalArgumentException("该用户存在历史借阅记录，请使用注销保留记录");
        }
        if (userMapper.deleteById(id) != 1) {
            throw new IllegalArgumentException("用户删除失败，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void updateStatus(Integer id, Integer statusCode) {
        UserStatus targetStatus = UserStatus.fromCode(statusCode);
        LibraryUser user = getUserForUpdate(id);
        UserStatus currentStatus = UserStatus.fromCode(user.getStatus());
        if (currentStatus == UserStatus.CANCELLED && targetStatus != UserStatus.CANCELLED) {
            throw new IllegalArgumentException("已注销用户不能恢复，请重新新增用户");
        }
        if (currentStatus != targetStatus && userMapper.updateStatus(id, statusCode) != 1) {
            throw new IllegalArgumentException("用户状态修改失败，请刷新后重试");
        }
    }

    private LibraryUser getUser(Integer id) {
        LibraryUser user = userMapper.selectById(id);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        return user;
    }

    private LibraryUser getUserForUpdate(Integer id) {
        LibraryUser user = userMapper.selectByIdForUpdate(id);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        return user;
    }

    private void validateRole(Integer roleId) {
        if (userMapper.countRoleById(roleId) == 0) {
            throw new IllegalArgumentException("所选角色不存在");
        }
    }

    private void validateUsername(String username, Integer excludeId) {
        if (userMapper.countByUsername(username, excludeId) > 0) {
            throw new IllegalArgumentException("学号/工号已存在");
        }
    }

    private void normalizeRequest(UserSaveRequest request) {
        request.setUsername(request.getUsername().trim());
        request.setRealName(request.getRealName().trim());
        request.setGender(request.getGender() == null ? 0 : request.getGender());
        request.setPhone(trimToNull(request.getPhone()));
        request.setEmail(trimToNull(request.getEmail()));
    }

    private String trimToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}