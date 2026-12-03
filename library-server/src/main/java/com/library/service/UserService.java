package com.library.service;

import com.library.common.PageResult;
import com.library.dto.RoleOption;
import com.library.dto.UserQuery;
import com.library.dto.UserSaveRequest;
import com.library.entity.LibraryUser;

import java.util.List;

/**
 * 用户管理业务接口，定义用户维护、删除校验和状态变更能力。
 *
 * @author Kimi
 * @date 2026-12-03
 */
public interface UserService {

    /**
     * 按组合条件分页查询用户，不返回登录密码。
     *
     * @param query 用户筛选和分页条件
     * @return 用户分页结果
     */
    PageResult<LibraryUser> pageUsers(UserQuery query);

    /**
     * 查询用户表单使用的角色选项。
     *
     * @return 角色选项列表
     */
    List<RoleOption> listRoles();

    /**
     * 新增用户并对初始密码进行加密。
     *
     * @param request 用户保存参数
     */
    void createUser(UserSaveRequest request);

    /**
     * 修改用户信息，密码为空时保留原密码。
     *
     * @param id 用户ID
     * @param request 用户保存参数
     */
    void updateUser(Integer id, UserSaveRequest request);

    /**
     * 删除符合业务约束的用户。
     *
     * @param id 用户ID
     */
    void deleteUser(Integer id);

    /**
     * 修改用户状态，冻结仅限制借书，注销后不可恢复。
     *
     * @param id 用户ID
     * @param status 目标状态编码
     */
    void updateStatus(Integer id, Integer status);
}