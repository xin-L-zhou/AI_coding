package com.library.mapper;

import com.library.dto.LoginCredential;
import com.library.dto.ReaderOption;
import com.library.dto.RoleOption;
import com.library.dto.UserQuery;
import com.library.dto.UserSaveRequest;
import com.library.entity.LibraryUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户数据访问接口，提供用户维护、角色选项及借阅身份查询。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Mapper
public interface UserMapper {

    /** @param query 用户筛选条件 @return 当前页用户列表 */
    List<LibraryUser> selectPage(@Param("query") UserQuery query);

    /** @param query 用户筛选条件 @return 用户总数 */
    long countUsers(@Param("query") UserQuery query);

    /** @param id 用户ID @return 用户及角色信息 */
    LibraryUser selectById(Integer id);

    /** @param username 登录账号 @return 含加密密码的登录凭据 */
    LoginCredential selectLoginCredential(String username);

    /** @param id 用户ID @return 用户及角色信息，并锁定用户记录 */
    LibraryUser selectByIdForUpdate(Integer id);

    /** @return 角色编码为READER的轻量读者选项 */
    List<ReaderOption> selectReaders();

    /** @return 用户表单角色选项 */
    List<RoleOption> selectRoles();

    /** @param roleId 角色ID @return 角色记录数 */
    int countRoleById(Integer roleId);

    /** @param username 登录账号 @param excludeId 唯一性校验时排除的用户ID @return 同账号用户数量 */
    int countByUsername(@Param("username") String username, @Param("excludeId") Integer excludeId);

    /** @param userId 用户ID @return 未归还借阅记录数 */
    int countUnreturnedByUserId(Integer userId);

    /** @param userId 用户ID @return 借阅历史记录数 */
    int countBorrowHistoryByUserId(Integer userId);

    /** @param request 用户保存参数 @param encodedPassword 加密后的密码 @return 受影响行数 */
    int insertUser(@Param("request") UserSaveRequest request,
                   @Param("encodedPassword") String encodedPassword);

    /** @param id 用户ID @param request 用户保存参数 @param encodedPassword 新加密密码，为空时保留原密码 @return 受影响行数 */
    int updateUser(@Param("id") Integer id,
                   @Param("request") UserSaveRequest request,
                   @Param("encodedPassword") String encodedPassword);

    /** @param id 用户ID @param status 用户状态编码 @return 受影响行数 */
    int updateStatus(@Param("id") Integer id, @Param("status") Integer status);

    /** @param id 用户ID @return 受影响行数 */
    int deleteById(Integer id);
}