package com.library.mapper;

import com.library.dto.RoleQuery;
import com.library.dto.RoleSaveRequest;
import com.library.entity.Role;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色数据访问接口，提供角色维护、用户占用统计和权限关系持久化。
 *
 * @author Kimi
 * @date 2026-12-03
 */
@Mapper
public interface RoleMapper {

    /** @param query 角色筛选条件 @return 当前页角色及用户数量 */
    List<Role> selectPage(@Param("query") RoleQuery query);

    /** @param query 角色筛选条件 @return 角色总数 */
    long countRoles(@Param("query") RoleQuery query);

    /** @param id 角色ID @return 角色实体 */
    Role selectById(Integer id);

    /** @param id 角色ID @return 已加行锁的角色实体 */
    Role selectByIdForUpdate(Integer id);

    /** @param roleCode 角色编码 @param excludeId 唯一性校验时排除的角色ID @return 同编码角色数量 */
    int countByRoleCode(@Param("roleCode") String roleCode, @Param("excludeId") Integer excludeId);

    /** @param roleName 角色名称 @param excludeId 唯一性校验时排除的角色ID @return 同名角色数量 */
    int countByRoleName(@Param("roleName") String roleName, @Param("excludeId") Integer excludeId);

    /** @param roleId 角色ID @return 使用该角色的用户数量 */
    int countUsersByRoleId(Integer roleId);

    /** @param role 角色实体 @return 受影响行数 */
    int insertRole(Role role);

    /** @param id 角色ID @param request 角色保存参数 @return 受影响行数 */
    int updateRole(@Param("id") Integer id, @Param("request") RoleSaveRequest request);

    /** @param id 角色ID @return 受影响行数 */
    int deleteById(Integer id);

    /** @param roleId 角色ID @return 已分配的权限编码 */
    List<String> selectPermissionCodes(Integer roleId);

    /** @param roleId 角色ID @return 删除的旧权限关系行数 */
    int deletePermissionsByRoleId(Integer roleId);

    /** @param roleId 角色ID @param permissionCodes 待分配的权限编码 @return 新增权限关系行数 */
    int insertPermissions(@Param("roleId") Integer roleId,
                          @Param("permissionCodes") List<String> permissionCodes);
}