/**
 * 角色权限请求封装：提供角色维护和权限树分配操作。
 */
import request from '../utils/request'

/** @param {Object} params 角色筛选与分页条件 @returns {Promise<Object>} 角色分页结果 */
export function getRoleList(params) {
  return request.get('/roles', { params })
}

/** @param {Object} data 角色保存参数 @returns {Promise<void>} 请求完成状态 */
export function createRole(data) {
  return request.post('/roles', data)
}

/** @param {number} id 角色ID @param {Object} data 角色保存参数 @returns {Promise<void>} 请求完成状态 */
export function updateRole(id, data) {
  return request.put(`/roles/${id}`, data)
}

/** @param {number} id 角色ID @returns {Promise<void>} 请求完成状态 */
export function deleteRole(id) {
  return request.delete(`/roles/${id}`)
}

/** @returns {Promise<Array>} 按模块组织的权限树 */
export function getPermissionTree() {
  return request.get('/roles/permission-tree')
}

/** @param {number} id 角色ID @returns {Promise<Array>} 权限编码列表 */
export function getRolePermissions(id) {
  return request.get(`/roles/${id}/permissions`)
}

/** @param {number} id 角色ID @param {Array<string>} permissionCodes 权限编码列表 @returns {Promise<void>} 请求完成状态 */
export function saveRolePermissions(id, permissionCodes) {
  return request.put(`/roles/${id}/permissions`, { permissionCodes })
}

/** @returns {Promise<Object>} 当前用户最新权限上下文 */
export function getCurrentPermissionContext() {
  return request.get('/roles/current-permissions')
}