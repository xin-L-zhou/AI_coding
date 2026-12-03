/**
 * 统计请求封装：统一传递日期范围、分类及统计粒度等查询参数。
 */
import request from '../utils/request'

/** @param {Object} params 日期、分类和统计粒度 @returns {Promise<Array>} 借阅趋势数据 */
export function getBorrowTrend(params) {
  return request.get('/statistics/borrow-trend', { params })
}

/** @param {Object} params 日期和分类筛选条件 @returns {Promise<Array>} 分类借阅量及占比 */
export function getCategoryRatio(params) {
  return request.get('/statistics/category-ratio', { params })
}

/** @param {Object} params 日期、分类和TopN数量 @returns {Promise<Array>} 热门图书排行 */
export function getHotBooks(params) {
  return request.get('/statistics/hot-books', { params })
}