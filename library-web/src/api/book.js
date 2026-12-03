/**
 * 图书管理请求封装：覆盖图书检索、维护、上下架、库存调整和分类选项。
 */
import request from '../utils/request'

/** @param {Object} params 图书筛选与分页条件 @returns {Promise<Object>} 图书分页结果 */
export function getBookList(params) {
  return request.get('/books', { params })
}

/** @param {number} id 图书ID @returns {Promise<Object>} 图书详情 */
export function getBookDetail(id) {
  return request.get(`/books/${id}`)
}

/** @param {Object} data 图书基础信息与初始库存 @returns {Promise<number>} 新增图书ID */
export function createBook(data) {
  return request.post('/books', data)
}

/** @param {number} id 图书ID @param {Object} data 图书基础信息 @returns {Promise<void>} 请求完成状态 */
export function updateBook(id, data) {
  return request.put(`/books/${id}`, data)
}

/** @param {number} id 图书ID @returns {Promise<void>} 请求完成状态 */
export function deleteBook(id) {
  return request.delete(`/books/${id}`)
}

/** @param {number} id 图书ID @param {Object} data 状态及下架原因 @returns {Promise<Object>} 最新状态 */
export function updateBookStatus(id, data) {
  return request.put(`/books/${id}/status`, data)
}

/** @param {number} id 图书ID @param {Object} data 库存变动参数 @returns {Promise<Object>} 库存流水 */
export function changeBookStock(id, data) {
  return request.post(`/books/${id}/stock`, data)
}

/** @returns {Promise<Array>} 图书分类选项 */
export function getBookCategories() {
  return request.get('/books/categories')
}