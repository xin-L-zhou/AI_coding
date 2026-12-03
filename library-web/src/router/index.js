/**
 * 前端路由表与登录守卫：业务页面默认要求令牌，登录页为公开路由。
 */
import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import BookListView from '../views/BookListView.vue'
import CategoryManageView from '../views/CategoryManageView.vue'
import BorrowManageView from '../views/BorrowManageView.vue'
import UserManageView from '../views/UserManageView.vue'
import RoleManageView from '../views/RoleManageView.vue'
import LoginView from '../views/LoginView.vue'
import { TOKEN_STORAGE_KEY } from '../utils/request'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: LoginView,
      meta: { public: true },
    },
    {
      path: '/',
      name: 'Home',
      component: HomeView,
    },
    {
      path: '/books',
      name: 'BookList',
      component: BookListView,
    },
    {
      path: '/categories',
      name: 'CategoryManage',
      component: CategoryManageView,
    },
    {
      path: '/borrows',
      name: 'BorrowManage',
      component: BorrowManageView,
    },
    {
      path: '/users',
      name: 'UserManage',
      component: UserManageView,
    },
    {
      path: '/roles',
      name: 'RoleManage',
      component: RoleManageView,
    },
    {
      path: '/statistics',
      name: 'Statistics',
      component: () => import('../views/StatisticsView.vue'),
    },
    {
      path: '/overdues',
      name: 'OverdueManage',
      component: () => import('../views/OverdueManageView.vue'),
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

/**
 * 在每次导航前检查本地令牌，并记录受保护页面的回跳地址。
 * @param {Object} to 目标路由
 * @returns {boolean|Object} 允许导航返回true，否则返回重定向路由
 */
router.beforeEach((to) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY)
  if (!token && !to.meta.public) {
    return { name: 'Login', query: { redirect: to.fullPath } }
  }
  if (token && to.name === 'Login') {
    return { name: 'Home' }
  }
  return true
})

export default router