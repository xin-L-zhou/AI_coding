/**
 * 借阅请求封装：提供工作台上下文、借阅记录查询和借还续操作。
 */
import request from '../utils/request'

/** @returns {Promise<Object>} 当前用户权限范围内的借阅工作台上下文 */
export function getBorrowContext() {
  return request.get('/borrows/context')
}

/** @param {Object} params 借阅筛选与分页条件 @returns {Promise<Object>} 借阅分页结果 */
export function getBorrowRecords(params) {
  return request.get('/borrows', { params })
}

/** @param {Object} data 读者、图书和借期参数 @returns {Promise<Object>} 新增借阅记录 */
export function createBorrow(data) {
  return request.post('/borrows', data)
}

/** @param {number} recordId 借阅记录ID @returns {Promise<Object>} 归还后的借阅记录 */
export function returnBorrow(recordId) {
  return request.put(`/borrows/${recordId}/return`)
}

/** @param {number} recordId 借阅记录ID @param {number} renewDays 续借天数 @returns {Promise<Object>} 续借后的借阅记录 */
export function renewBorrow(recordId, renewDays) {
  return request.put(`/borrows/${recordId}/renew`, { renewDays })
}