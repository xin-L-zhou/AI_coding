<!-- 登录页面，提交账号密码并在认证成功后恢复权限上下文和回跳地址；无props，不对外触发自定义事件。 -->
<script setup>
// 登录表单仅在用户主动提交时发起认证，避免页面挂载即请求。
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login, permissionState } from '../utils/permission'

const route = useRoute()
const router = useRouter()
const loginForm = reactive({ username: '', password: '' })
const errorMessage = ref('')

/** 提交登录表单，成功后跳转原访问地址或首个授权菜单。 */
async function submitLogin() {
  errorMessage.value = ''
  const username = loginForm.username.trim()
  if (!username || !loginForm.password) {
    errorMessage.value = '请输入学号/工号和密码'
    return
  }
  // 登录前同步校验学号工号格式，及时向用户提示输入问题。
  if (!/^\d+$/.test(username)) {
    errorMessage.value = '学号/工号只能输入数字'
    return
  }

  try {
    const context = await login({ username, password: loginForm.password })
    const menuPaths = new Set(context.menus.map((menu) => menu.path))
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const target = redirect.startsWith('/') && !redirect.startsWith('//') && menuPaths.has(redirect)
      ? redirect
      : context.menus[0]?.path || '/'
    await router.replace(target)
  } catch (error) {
    errorMessage.value = error.message
    loginForm.password = ''
  }
}
</script>

<template>
  <main class="login-page">
    <div class="background-orb orb-one" aria-hidden="true"></div>
    <div class="background-orb orb-two" aria-hidden="true"></div>

    <section class="login-card" aria-label="图书馆管理系统登录">
      <div class="login-panel">
        <div class="panel-content">
          <div class="system-mark" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none">
              <path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H11v16H6.5A2.5 2.5 0 0 0 4 21.5v-16Z" />
              <path d="M20 5.5A2.5 2.5 0 0 0 17.5 3H13v16h4.5a2.5 2.5 0 0 1 2.5 2.5v-16Z" />
            </svg>
          </div>
          <p class="system-eyebrow">LIBRARY MANAGEMENT</p>
          <h1>图书馆管理系统</h1>
          <p class="system-subtitle">统一身份认证 · 开启智慧阅读管理</p>

          <form class="login-form" @submit.prevent="submitLogin">
            <label class="form-field">
              <span>学号 / 工号</span>
              <div class="input-shell">
                <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
                  <circle cx="12" cy="8" r="3.5" />
                  <path d="M5 20c.6-4 3-6 7-6s6.4 2 7 6" />
                </svg>
                <input
                  v-model="loginForm.username"
                  type="text"
                  inputmode="numeric"
                  maxlength="50"
                  autocomplete="username"
                  placeholder="请输入纯数字学号或工号"
                  autofocus
                />
              </div>
            </label>

            <label class="form-field">
              <span>登录密码</span>
              <div class="input-shell">
                <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
                  <rect x="5" y="10" width="14" height="11" rx="2" />
                  <path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3" />
                </svg>
                <input
                  v-model="loginForm.password"
                  type="password"
                  maxlength="100"
                  autocomplete="current-password"
                  placeholder="请输入登录密码"
                />
              </div>
            </label>

            <p v-if="errorMessage" class="login-error" role="alert">{{ errorMessage }}</p>

            <button class="login-button" type="submit" :disabled="permissionState.loading">
              <span>{{ permissionState.loading ? '正在登录...' : '登 录' }}</span>
              <svg v-if="!permissionState.loading" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <path d="M5 12h14M14 7l5 5-5 5" />
              </svg>
            </button>
          </form>

          <p class="login-note">请使用管理员分配的学号/工号登录系统</p>
        </div>
      </div>

      <div class="brand-panel">
        <div class="grid-lines" aria-hidden="true"></div>
        <div class="brand-copy">
          <span>READ · CONNECT · DISCOVER</span>
          <h2>让每一本书<br />都被更好地发现</h2>
          <p>馆藏、借阅与读者服务，一站式协同管理</p>
        </div>

        <svg class="book-illustration" viewBox="0 0 520 390" fill="none" aria-label="书籍主题插画" role="img">
          <defs>
            <linearGradient id="platform" x1="90" y1="280" x2="430" y2="360" gradientUnits="userSpaceOnUse">
              <stop stop-color="#2F7CF6" />
              <stop offset="1" stop-color="#6538D0" />
            </linearGradient>
            <linearGradient id="bookCover" x1="180" y1="90" x2="340" y2="275" gradientUnits="userSpaceOnUse">
              <stop stop-color="#64E6FF" />
              <stop offset="1" stop-color="#3775F5" />
            </linearGradient>
            <filter id="bookGlow" x="100" y="20" width="320" height="320" filterUnits="userSpaceOnUse">
              <feGaussianBlur stdDeviation="14" result="blur" />
              <feMerge><feMergeNode in="blur" /><feMergeNode in="SourceGraphic" /></feMerge>
            </filter>
          </defs>
          <ellipse cx="267" cy="330" rx="190" ry="34" fill="#020B2E" fill-opacity=".65" />
          <path d="M70 294 260 222 455 294 264 371 70 294Z" fill="url(#platform)" />
          <path d="M70 294v18l194 76 191-76v-18L264 371 70 294Z" fill="#173A9C" />
          <path d="m105 295 159-56 156 56-158 60-157-60Z" fill="#14255F" />
          <path d="M128 108v144M405 95v160M87 172v80M439 167v86" stroke="#3989FF" stroke-width="3" stroke-linecap="round" opacity=".55" />
          <g filter="url(#bookGlow)">
            <path d="M259 104c-38-30-82-35-121-23v142c44-12 84-2 121 30V104Z" fill="url(#bookCover)" />
            <path d="M264 104c38-30 82-35 121-23v142c-44-12-84-2-121 30V104Z" fill="url(#bookCover)" />
            <path d="M262 106v147" stroke="#C7F6FF" stroke-width="5" stroke-linecap="round" />
            <path d="M155 103c34-5 63 3 88 23M155 132c34-5 63 3 88 23M155 161c34-5 63 3 88 23M369 103c-34-5-63 3-88 23M369 132c-34-5-63 3-88 23M369 161c-34-5-63 3-88 23" stroke="#E6FCFF" stroke-width="5" stroke-linecap="round" opacity=".82" />
            <path d="M138 223c44-12 84-2 121 30 37-32 82-42 126-30v18c-44-12-84-2-126 30-37-32-77-42-121-30v-18Z" fill="#7357E8" />
          </g>
          <circle cx="119" cy="75" r="5" fill="#64E6FF" />
          <circle cx="413" cy="209" r="4" fill="#8E7CFF" />
          <circle cx="100" cy="241" r="3" fill="#64E6FF" />
          <path d="m404 59 4 11 11 4-11 4-4 11-4-11-11-4 11-4 4-11ZM117 183l3 8 8 3-8 3-3 8-3-8-8-3 8-3 3-8Z" fill="#76DDFF" />
        </svg>

        <div class="brand-footer">
          <span class="pulse-dot" aria-hidden="true"></span>
          知识汇聚 · 服务同行
        </div>
      </div>
    </section>
    <footer class="page-footer">LIBRARY MANAGEMENT SYSTEM · 图书馆管理系统</footer>
  </main>
</template>

<style scoped>
.login-page {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 36px 24px 24px;
  overflow: hidden;
  background: radial-gradient(circle at 50% 0, #fff 0, #edf3ff 48%, #e5edfc 100%);
}

.background-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  pointer-events: none;
}

.orb-one {
  top: -180px;
  right: -120px;
  width: 480px;
  height: 480px;
  background: radial-gradient(circle, rgb(69 130 246 / 14%), transparent 70%);
}

.orb-two {
  bottom: -220px;
  left: -120px;
  width: 520px;
  height: 520px;
  background: radial-gradient(circle, rgb(107 78 210 / 12%), transparent 70%);
}

.login-card {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 46% 54%;
  width: min(1120px, 100%);
  min-height: 620px;
  overflow: hidden;
  border: 1px solid rgb(255 255 255 / 70%);
  border-radius: 22px;
  background: #fff;
  box-shadow: 0 32px 80px rgb(25 61 135 / 20%), 0 4px 18px rgb(25 61 135 / 8%);
}

.login-panel {
  position: relative;
  display: flex;
  align-items: center;
  padding: 54px 66px;
  background: linear-gradient(145deg, #0c55d5 0%, #146ee9 58%, #2688f4 100%);
}

.login-panel::after {
  position: absolute;
  right: -90px;
  bottom: -120px;
  width: 320px;
  height: 320px;
  border: 55px solid rgb(255 255 255 / 4%);
  border-radius: 50%;
  content: "";
}

.panel-content {
  position: relative;
  z-index: 1;
  width: 100%;
}

.system-mark {
  display: grid;
  width: 52px;
  height: 52px;
  margin-bottom: 24px;
  border: 1px solid rgb(255 255 255 / 26%);
  border-radius: 15px;
  color: #fff;
  background: rgb(255 255 255 / 12%);
  box-shadow: inset 0 1px 0 rgb(255 255 255 / 18%);
  place-items: center;
}

.system-mark svg {
  width: 29px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.system-eyebrow {
  margin-bottom: 10px;
  color: rgb(255 255 255 / 62%);
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 2.4px;
}

h1 {
  margin-bottom: 12px;
  color: #fff;
  font-size: clamp(27px, 3vw, 34px);
  letter-spacing: 2px;
}

.system-subtitle {
  color: rgb(255 255 255 / 70%);
  font-size: 13px;
  letter-spacing: 0.5px;
}

.login-form {
  margin-top: 42px;
}

.form-field {
  display: block;
  margin-bottom: 22px;
}

.form-field > span {
  display: block;
  margin-bottom: 9px;
  color: rgb(255 255 255 / 84%);
  font-size: 12px;
}

.input-shell {
  display: flex;
  gap: 11px;
  align-items: center;
  height: 48px;
  padding: 0 15px;
  border: 1px solid rgb(255 255 255 / 20%);
  border-radius: 8px;
  background: rgb(255 255 255 / 13%);
  transition: border-color 0.2s, background 0.2s, box-shadow 0.2s;
}

.input-shell:focus-within {
  border-color: rgb(255 255 255 / 70%);
  background: rgb(255 255 255 / 19%);
  box-shadow: 0 0 0 3px rgb(255 255 255 / 8%);
}

.input-shell svg {
  flex-shrink: 0;
  width: 18px;
  color: rgb(255 255 255 / 70%);
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.input-shell input {
  width: 100%;
  border: 0;
  outline: 0;
  color: #fff;
  background: transparent;
  font: inherit;
  font-size: 14px;
}

.input-shell input::placeholder {
  color: rgb(255 255 255 / 48%);
}

.login-error {
  margin: -5px 0 16px;
  padding: 10px 12px;
  border: 1px solid rgb(255 215 221 / 30%);
  border-radius: 7px;
  color: #fff0f2;
  background: rgb(133 24 53 / 28%);
  font-size: 12px;
}

.login-button {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
  height: 49px;
  margin-top: 10px;
  border: 0;
  border-radius: 8px;
  color: #1559c9;
  background: #fff;
  box-shadow: 0 10px 25px rgb(5 42 111 / 20%);
  font: inherit;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 3px;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.login-button:hover:not(:disabled) {
  box-shadow: 0 13px 30px rgb(5 42 111 / 28%);
  transform: translateY(-1px);
}

.login-button:disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.login-button svg {
  width: 19px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
}

.login-note {
  margin-top: 24px;
  color: rgb(255 255 255 / 52%);
  font-size: 11px;
  text-align: center;
}

.brand-panel {
  position: relative;
  overflow: hidden;
  color: #fff;
  background: radial-gradient(circle at 55% 44%, #183b91 0, #0b1f5a 43%, #07133d 100%);
}

.grid-lines {
  position: absolute;
  inset: 0;
  opacity: 0.12;
  background-image: linear-gradient(rgb(110 157 255 / 35%) 1px, transparent 1px), linear-gradient(90deg, rgb(110 157 255 / 35%) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: linear-gradient(to bottom, #000, transparent 80%);
}

.brand-copy {
  position: relative;
  z-index: 1;
  padding: 54px 52px 0;
}

.brand-copy > span {
  color: #6fccea;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 2.2px;
}

.brand-copy h2 {
  margin: 14px 0 12px;
  font-size: 29px;
  font-weight: 600;
  line-height: 1.45;
  letter-spacing: 2px;
}

.brand-copy p {
  color: rgb(196 215 255 / 60%);
  font-size: 12px;
}

.book-illustration {
  position: absolute;
  right: 2%;
  bottom: 34px;
  width: 88%;
  max-height: 390px;
}

.brand-footer {
  position: absolute;
  right: 36px;
  bottom: 25px;
  display: flex;
  gap: 8px;
  align-items: center;
  color: rgb(184 207 255 / 52%);
  font-size: 10px;
  letter-spacing: 1.2px;
}

.pulse-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #61d6f3;
  box-shadow: 0 0 0 5px rgb(97 214 243 / 10%);
}

.page-footer {
  position: relative;
  z-index: 1;
  margin-top: 25px;
  color: #98a7c3;
  font-size: 10px;
  letter-spacing: 1.4px;
}

@media (max-width: 900px) {
  .login-card {
    grid-template-columns: 1fr;
    width: min(520px, 100%);
  }

  .brand-panel {
    display: none;
  }

  .login-panel {
    padding: 48px 56px;
  }
}

@media (max-width: 520px) {
  .login-page {
    padding: 18px;
  }

  .login-card {
    min-height: auto;
    border-radius: 16px;
  }

  .login-panel {
    padding: 38px 28px;
  }

  .page-footer {
    font-size: 8px;
    letter-spacing: 0.7px;
  }
}
</style>