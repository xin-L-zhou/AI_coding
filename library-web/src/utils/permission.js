/**
 * 全局权限状态：共享登录令牌、当前用户、权限编码和菜单，并提供会话恢复与清理。
 */
import { reactive } from 'vue'
import { getCurrentUser, login as loginRequest } from '../api/auth'
import { TOKEN_STORAGE_KEY } from './request'

export { TOKEN_STORAGE_KEY }

/** 跨组件共享的响应式权限状态。 */
export const permissionState = reactive({
  token: localStorage.getItem(TOKEN_STORAGE_KEY) || '',
  currentUser: null,
  permissions: [],
  menus: [],
  loading: false,
  errorMessage: '',
})

/**
 * 判断当前用户是否具有指定功能权限，供按钮和入口显隐使用。
 * @param {string} permissionCode 权限编码
 * @returns {boolean} 已授权时返回true
 */
export function hasPermission(permissionCode) {
  return permissionState.permissions.includes(permissionCode)
}

/** 将服务端权限上下文写入共享状态，空菜单和权限统一回退为空数组。 */
function applyPermissionContext(context) {
  permissionState.currentUser = context.currentUser
  permissionState.permissions = context.permissions || []
  permissionState.menus = context.menus || []
}

/**
 * 提交登录并保存令牌和权限上下文。
 * @param {Object} credentials 登录账号和密码
 * @returns {Promise<Object>} 登录权限上下文
 */
export async function login(credentials) {
  permissionState.loading = true
  permissionState.errorMessage = ''
  try {
    const context = await loginRequest(credentials)
    permissionState.token = context.token
    localStorage.setItem(TOKEN_STORAGE_KEY, context.token)
    applyPermissionContext(context)
    return context
  } catch (error) {
    permissionState.errorMessage = error.message
    throw error
  } finally {
    permissionState.loading = false
  }
}

/** 应用初始化时根据本地令牌恢复用户权限，无令牌或请求失败时清理会话。 */
export async function loadPermissionContext() {
  if (!permissionState.token) {
    clearPermissionContext()
    return null
  }

  permissionState.loading = true
  permissionState.errorMessage = ''
  try {
    const context = await getCurrentUser()
    applyPermissionContext(context)
    return context
  } catch (error) {
    clearPermissionContext()
    permissionState.errorMessage = error.message
    throw error
  } finally {
    permissionState.loading = false
  }
}

/** 退出登录或认证失效时清空内存状态及本地令牌。 */
export function clearPermissionContext() {
  permissionState.token = ''
  permissionState.currentUser = null
  permissionState.permissions = []
  permissionState.menus = []
  permissionState.errorMessage = ''
  localStorage.removeItem(TOKEN_STORAGE_KEY)
}