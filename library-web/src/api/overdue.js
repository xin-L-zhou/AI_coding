/**
 * 逾期管理请求封装：提供逾期上下文、清单、归还续借处理和站内通知。
 */
import request from '../utils/request'

/** @returns {Promise<Object>} 当前用户权限范围内的逾期工作台上下文 */
export function fetchOverdueContext() {
  return request.get('/overdues/context')
}

/** @param {Object} params 逾期筛选与分页条件 @returns {Promise<Object>} 逾期记录分页结果 */
export function fetchOverdues(params) {
  return request.get('/overdues', { params })
}

/** @param {number} borrowId 借阅记录ID @param {Object} data 归还或续借处理参数 @returns {Promise<Object>} 逾期处理记录 */
export function handleOverdue(borrowId, data) {
  return request.post(`/overdues/${borrowId}/handle`, data)
}

/** @param {number} borrowId 借阅记录ID @returns {Promise<Object>} 新增站内通知 */
export function createOverdueNotification(borrowId) {
  return request.post(`/overdues/${borrowId}/notifications`)
}

/** @param {Object} params 通知分页条件 @returns {Promise<Object>} 通知分页结果 */
export function fetchOverdueNotifications(params) {
  return request.get('/overdues/notifications', { params })
}