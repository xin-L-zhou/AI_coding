/**
 * 用户管理请求封装：提供用户分页、角色选项、用户维护和状态调整。
 */
import request from '../utils/request'

/** @param {Object} params 用户筛选与分页条件 @returns {Promise<Object>} 用户分页结果 */
export function getUserList(params) {
  return request.get('/users', { params })
}

/** @returns {Promise<Array>} 用户表单角色选项 */
export function getRoleOptions() {
  return request.get('/users/roles')
}

/** @param {Object} data 用户保存参数，包含初始密码 @returns {Promise<void>} 请求完成状态 */
export function createUser(data) {
  return request.post('/users', data)
}

/** @param {number} id 用户ID @param {Object} data 用户保存参数 @returns {Promise<void>} 请求完成状态 */
export function updateUser(id, data) {
  return request.put(`/users/${id}`, data)
}

/** @param {number} id 用户ID @returns {Promise<void>} 请求完成状态 */
export function deleteUser(id) {
  return request.delete(`/users/${id}`)
}

/** @param {number} id 用户ID @param {number} status 用户状态编码 @returns {Promise<void>} 请求完成状态 */
export function updateUserStatus(id, status) {
  return request.put(`/users/${id}/status`, { status })
}