import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import uview from 'uview-plus'
import App from './App.vue'

export function createApp() {
  const app = createSSRApp(App)
  const pinia = createPinia()
  app.use(pinia)
  app.use(uview)
  return { app }
}
