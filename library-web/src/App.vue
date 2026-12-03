<!-- 应用根组件，提供登录态恢复、角色权限导航和路由出口。 -->
<script setup>
import { onMounted } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import {
  clearPermissionContext,
  loadPermissionContext,
  permissionState,
} from './utils/permission'

const route = useRoute()
const router = useRouter()

/** 应用挂载且存在令牌时恢复权限上下文，当前路径不可见时跳转首个授权菜单。 */
async function restoreSession() {
  try {
    const context = await loadPermissionContext()
    if (context && !context.menus.some((menu) => menu.path === route.path) && context.menus.length) {
      await router.push(context.menus[0].path)
    }
  } catch {
    // 请求拦截器会清理失效Token并跳转登录页。
  }
}

/** 点击退出登录时清理本地会话并返回登录页。 */
function logout() {
  clearPermissionContext()
  router.replace('/login')
}

onMounted(() => {
  if (!route.meta.public && permissionState.token) restoreSession()
})
</script>

<template>
  <RouterView v-if="route.meta.public" />
  <div v-else class="layout">
    <header class="topbar">
      <div class="topbar-inner">
        <RouterLink class="brand" to="/" aria-label="图书馆管理系统首页">
          <span class="brand-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none">
              <path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H11v16H6.5A2.5 2.5 0 0 0 4 21.5v-16Z" />
              <path d="M20 5.5A2.5 2.5 0 0 0 17.5 3H13v16h4.5a2.5 2.5 0 0 1 2.5 2.5v-16Z" />
            </svg>
          </span>
          <span class="brand-copy">
            <strong>图书馆管理系统</strong>
            <small>LIBRARY MANAGEMENT</small>
          </span>
        </RouterLink>

        <nav class="navigation" aria-label="主导航">
          <RouterLink v-for="menu in permissionState.menus" :key="menu.path" :to="menu.path">
            {{ menu.title }}
          </RouterLink>
        </nav>

        <div class="account-area">
          <div v-if="permissionState.currentUser" class="environment">
            <span class="status-dot" aria-hidden="true"></span>
            {{ permissionState.currentUser.realName }} · {{ permissionState.currentUser.roleName }}
          </div>
          <button type="button" class="logout-button" @click="logout">退出登录</button>
        </div>
      </div>
    </header>

    <div v-if="permissionState.errorMessage" class="identity-error">{{ permissionState.errorMessage }}</div>

    <div class="workspace-bar">
      <div class="workspace-copy">
        <span class="workspace-title">图书馆运营工作台</span>
        <span class="workspace-description">图书资料与馆藏信息管理</span>
      </div>
      <span class="workspace-tag">LIBRARY CONSOLE</span>
    </div>

    <main class="main-content">
      <RouterView :key="permissionState.currentUser?.id || 'anonymous'" />
    </main>

    <footer class="footer">图书馆管理系统 · 让每一次阅读都有收获</footer>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.topbar {
  position: relative;
  z-index: 10;
  color: #fff;
  background: linear-gradient(112deg, #4c1d95 0%, #6d28d9 48%, #5b43c7 100%);
  box-shadow: 0 8px 24px rgb(76 29 149 / 16%);
}

.topbar::after {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  height: 1px;
  background: rgb(255 255 255 / 20%);
  content: "";
}

.topbar-inner {
  display: flex;
  align-items: center;
  width: min(1600px, calc(100% - 48px));
  height: 74px;
  margin: 0 auto;
}

.brand {
  display: inline-flex;
  flex-shrink: 0;
  gap: 12px;
  align-items: center;
  color: #fff;
  text-decoration: none;
}

.brand-icon {
  display: grid;
  width: 40px;
  height: 40px;
  border: 1px solid rgb(255 255 255 / 28%);
  border-radius: 11px;
  background: rgb(255 255 255 / 12%);
  place-items: center;
}

.brand-icon svg {
  width: 24px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.brand-copy strong {
  font-size: 19px;
  letter-spacing: 1px;
}

.brand-copy small {
  color: rgb(255 255 255 / 62%);
  font-size: 9px;
  letter-spacing: 1.8px;
}

.navigation {
  display: flex;
  align-self: stretch;
  gap: 4px;
  margin-left: 30px;
}

.navigation a {
  position: relative;
  display: flex;
  align-items: center;
  padding: 0 14px;
  border: 1px solid transparent;
  color: rgb(255 255 255 / 76%);
  font-size: 14px;
  text-decoration: none;
  transition: background 0.2s, color 0.2s;
}

.navigation a::after {
  position: absolute;
  right: 18px;
  bottom: 12px;
  left: 18px;
  height: 2px;
  border-radius: 2px;
  background: #fff;
  content: "";
  opacity: 0;
  transform: scaleX(0.4);
  transition: opacity 0.2s, transform 0.2s;
}

.navigation a:hover,
.navigation a.router-link-exact-active {
  color: #fff;
  background: rgb(255 255 255 / 10%);
}

.navigation a.router-link-exact-active::after {
  opacity: 1;
  transform: scaleX(1);
}

.account-area {
  display: flex;
  flex-shrink: 0;
  gap: 9px;
  align-items: center;
  margin-left: auto;
}

.environment {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  padding: 7px 13px;
  border: 1px solid rgb(255 255 255 / 20%);
  border-radius: 999px;
  color: rgb(255 255 255 / 86%);
  background: rgb(255 255 255 / 9%);
  font-size: 12px;
}

.status-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #c4b5fd;
  box-shadow: 0 0 0 4px rgb(196 181 253 / 14%);
}

.logout-button {
  height: 32px;
  padding: 0 12px;
  border: 1px solid rgb(255 255 255 / 24%);
  border-radius: 6px;
  color: rgb(255 255 255 / 82%);
  background: rgb(255 255 255 / 10%);
  font: inherit;
  font-size: 11px;
  cursor: pointer;
}

.logout-button:hover {
  color: #fff;
  background: rgb(255 255 255 / 18%);
}

.identity-error {
  width: min(1600px, calc(100% - 48px));
  margin: 12px auto 0;
  padding: 10px 14px;
  border: 1px solid #f3d8df;
  border-radius: 8px;
  color: #b45364;
  background: #fff8fa;
  font-size: 12px;
}

.workspace-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: min(1600px, calc(100% - 48px));
  margin: 18px auto 0;
  padding: 12px 20px;
  border: 1px solid var(--border-color);
  border-radius: 11px;
  background: rgb(255 255 255 / 88%);
  box-shadow: 0 4px 18px rgb(57 39 90 / 4%);
}

.workspace-copy {
  display: flex;
  gap: 18px;
  align-items: center;
}

.workspace-title {
  color: #514a64;
  font-size: 13px;
  font-weight: 700;
}

.workspace-description {
  color: #a09aaa;
  font-size: 12px;
}

.workspace-tag {
  color: #a89ec0;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 1.6px;
}

.main-content {
  flex: 1;
  width: min(1600px, calc(100% - 48px));
  margin: 20px auto 0;
}

.footer {
  width: min(1600px, calc(100% - 48px));
  margin: 28px auto 22px;
  color: #aaa4b4;
  font-size: 11px;
  letter-spacing: 0.5px;
  text-align: center;
}

@media (max-width: 900px) {
  .brand-copy small,
  .environment {
    display: none;
  }

  .navigation {
    margin-left: auto;
  }

  .workspace-description {
    display: none;
  }
}

@media (max-width: 640px) {
  .topbar-inner {
    flex-wrap: wrap;
    width: calc(100% - 28px);
    height: auto;
    padding-top: 12px;
  }

  .brand-icon {
    width: 34px;
    height: 34px;
  }

  .brand-copy strong {
    font-size: 16px;
  }

  .navigation {
    order: 3;
    width: 100%;
    height: 44px;
    margin: 8px 0 0;
    overflow-x: auto;
  }

  .navigation a {
    padding: 0 14px;
  }

  .workspace-bar,
  .main-content,
  .identity-error,
  .footer {
    width: calc(100% - 28px);
  }

  .workspace-bar {
    margin-top: 14px;
  }

  .workspace-tag {
    display: none;
  }
}
</style>