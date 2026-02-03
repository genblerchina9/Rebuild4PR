import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'

import App from './App.vue'
import router from './router'
import '@/assets/styles/index.scss'
import '@/styles/element-plus-fixes.css'

// 权限控制
import './permission'

// 自定义指令
import directives from '@/directives'

const app = createApp(App)

// 注册Element Plus图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

// 全局属性
app.config.globalProperties.$ELEMENT = {
  size: 'default',
  zIndex: 3000
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, {
  locale: zhCn,
})
app.use(directives)

// 等待路由初始导航完成（动态路由加载）后再挂载，避免 "No match found" 警告
router.isReady().then(() => {
  app.mount('#app')
})