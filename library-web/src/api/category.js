/**
 * 图书分类请求封装：提供分类树查询及分类增删改操作。
 */
import request from '../utils/request'

/** @param {Object} params 分类名称和上级分类筛选条件 @returns {Promise<Array>} 分类树 */
export function getCategoryTree(params) {
  return request.get('/categories', { params })
}

/** @param {number} id 分类ID @returns {Promise<Object>} 分类详情 */
export function getCategory(id) {
  return request.get(`/categories/${id}`)
}

/** @param {Object} data 分类保存参数 @returns {Promise<number>} 新增分类ID */
export function createCategory(data) {
  return request.post('/categories', data)
}

/** @param {number} id 分类ID @param {Object} data 分类保存参数 @returns {Promise<void>} 请求完成状态 */
export function updateCategory(id, data) {
  return request.put(`/categories/${id}`, data)
}

/** @param {number} id 分类ID @returns {Promise<void>} 请求完成状态 */
export function deleteCategory(id) {
  return request.delete(`/categories/${id}`)
}