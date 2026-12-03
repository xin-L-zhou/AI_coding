/**
 * 认证请求封装：提供账号登录和当前用户权限查询。
 */
import request from '../utils/request'

/**
 * 提交账号密码登录。
 * @param {Object} data 登录参数，包含username和password
 * @returns {Promise<Object>} 访问令牌及权限上下文
 */
export function login(data) {
  return request.post('/login', data)
}

/**
 * 获取当前登录用户信息，在应用初始化恢复会话时调用。
 * @returns {Promise<Object>} 用户身份、菜单和权限编码
 */
export function getCurrentUser() {
  return request.get('/me')
}