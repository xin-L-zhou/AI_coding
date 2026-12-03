/** 前端应用入口：注册路由并挂载根组件。 */
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './style.css'

createApp(App).use(router).mount('#app')