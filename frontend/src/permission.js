import router from './router'
import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'
import i18n from '@/locales'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({ showSpinner: false })

// 白名单路由
const whiteList = ['/login', '/404', '/401']

// 全局前置守卫
router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  // 显示进度条
  NProgress.start()

  // 设置页面标题
  const { t } = i18n.global
  const systemTitle = t('system.title')
  const menuTitle = to.meta.title ? t(`menu.${to.meta.title}`, to.meta.title) : ''
  document.title = menuTitle ? `${menuTitle} - ${systemTitle}` : systemTitle

  if (whiteList.includes(to.path)) {
    next()
    return
  }

  // 获取用户信息
  const hasToken = userStore.token
  if (hasToken) {
    if (to.path === '/login') {
      next({ path: '/' })
    } else {
      try {
        // 判断是否已获取用户信息
        const hasRoles = userStore.roles && userStore.roles.length > 0
        if (hasRoles) {
          next()
        } else {
          // 获取用户信息
          await userStore.getInfo()

          // 生成可访问的路由表
          const accessRoutes = await permissionStore.generateRoutes(userStore.permissions)

          // 动态添加可访问路由
          accessRoutes.forEach(route => {
            router.addRoute(route)
          })

          next({ ...to, replace: true })
        }
      } catch (error) {
        // 移除token并跳转登录页
        await userStore.resetToken()
        next(`/login?redirect=${to.path}`)
        NProgress.done()
      }
    }
  } else {
    // 没有token
    next(`/login?redirect=${to.path}`)
    NProgress.done()
  }
})

// 全局后置钩子
router.afterEach(() => {
  // 结束进度条
  NProgress.done()
})