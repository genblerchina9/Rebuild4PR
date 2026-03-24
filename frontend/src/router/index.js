/**
 * 路由配置
 * 采用动态路由模式，业务路由从数据库加载
 *
 * @author system
 * @version 2.0.0 - 完全动态路由版本
 */

import { createRouter, createWebHistory } from 'vue-router'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import Layout from '@/layouts/index.vue'
import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'
import i18n from '@/locales'

// NProgress 配置
NProgress.configure({ showSpinner: false })

/**
 * 静态路由
 * 这些路由不需要权限验证，在应用启动时就注册
 */
export const constantRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', hidden: true }
  },
  {
    path: '/dashboard',
    component: Layout,
    children: [
      {
        path: '',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页', icon: 'House', affix: true }
      }
    ]
  },
  {
    path: '/',
    redirect: '/dashboard',
    meta: { hidden: true }
  },
  {
    path: '/merchant/policy/:parentId/assets',
    component: Layout,
    meta: { hidden: true },
    children: [
      {
        path: '',
        name: 'AssetPolicyPage',
        component: () => import('@/views/merchant/policy/assets.vue'),
        meta: { title: '资源定价', hidden: true }
      }
    ]
  },
  {
    path: '/profile',
    component: Layout,
    meta: { hidden: true },
    children: [
      {
        path: '',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人中心' }
      }
    ]
  },
  // 合同列表页面（静态路由，防止动态路由加载前匹配到 /contract/amend/:contractId）
  {
    path: '/contract',
    component: Layout,
    redirect: '/contract',
    meta: { hidden: true },
    children: [
      {
        path: '',
        name: 'ContractList',
        component: () => import('@/views/merchant/contract/index.vue'),
        meta: { title: '合同列表', hidden: true }
      }
    ]
  },
  // 合同变更页面
  {
    path: '/contract/amend/:contractId',
    component: Layout,
    meta: { hidden: true },
    children: [
      {
        path: '',
        name: 'ContractAmend',
        component: () => import('@/views/merchant/contract/AmendPage.vue'),
        meta: { title: '合同变更', hidden: true }
      }
    ]
  },
  // 账单详情页面
  {
    path: '/bill/detail/:id',
    component: Layout,
    meta: { hidden: true },
    children: [
      {
        path: '',
        name: 'BillDetail',
        component: () => import('@/views/payment/bill/detail.vue'),
        meta: { title: '账单详情', hidden: true }
      }
    ]
  },
  // 收款登记页面（列表+新增）
  {
    path: '/payment/register',
    component: Layout,
    meta: { hidden: true },
    children: [
      {
        path: '',
        name: 'PaymentRegister',
        component: () => import('@/views/payment/register/index.vue'),
        meta: { title: '收款登记', hidden: true }
      },
      {
        path: 'add',
        name: 'PaymentRegisterAdd',
        component: () => import('@/views/payment/register/AddPage.vue'),
        meta: { title: '新增收款', hidden: true }
      },
      {
        path: 'edit/:id',
        name: 'PaymentRegisterEdit',
        component: () => import('@/views/payment/register/AddPage.vue'),
        meta: { title: '编辑收款', hidden: true }
      }
    ]
  },
  {
    path: '/system/printTemplate/designer',
    name: 'PrintTemplateDesigner',
    component: () => import('@/views/system/printTemplate/designer.vue'),
    meta: { title: '模板设计器', hidden: true }
  },
  {
    path: '/redirect',
    component: Layout,
    meta: { hidden: true },
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/redirect/index.vue'),
        meta: { hidden: true }
      }
    ]
  },
  {
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '404', hidden: true }
  },
  {
    path: '/401',
    name: 'Unauthorized',
    component: () => import('@/views/error/401.vue'),
    meta: { title: '401', hidden: true }
  }
]

/**
 * 创建路由实例
 * 只包含静态路由，动态路由在登录后通过 addRoute 添加
 */
const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: constantRoutes,
  scrollBehavior: () => ({ left: 0, top: 0 })
})

/**
 * 白名单路由 - 无需登录即可访问
 */
const whiteList = ['/login', '/404', '/401']

/**
 * 是否已添加动态路由的标记
 */
let dynamicRoutesAdded = false

/**
 * 全局前置守卫
 * 负责：
 * 1. 登录状态检查
 * 2. 动态路由生成和注册
 * 3. 页面标题设置
 */
router.beforeEach(async (to, from, next) => {
  console.log('[Router Guard] 导航:', from.path, '->', to.path, '已生成路由:', dynamicRoutesAdded)
  // 显示进度条
  NProgress.start()

  // 设置页面标题
  const { t } = i18n.global
  const systemTitle = t('system.title')
  const menuTitle = to.meta.title ? t(`menu.${to.meta.title}`, to.meta.title) : ''
  document.title = menuTitle ? `${menuTitle} - ${systemTitle}` : systemTitle

  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  // 1. 白名单路由直接放行
  if (whiteList.includes(to.path)) {
    next()
    return
  }

  // 2. 检查是否有Token
  const hasToken = userStore.token
  if (!hasToken) {
    // 没有token，跳转登录页
    next({ path: '/login', query: { redirect: to.fullPath } })
    NProgress.done()
    return
  }

  // 3. 已登录用户访问登录页，重定向到首页
  if (to.path === '/login') {
    next({ path: '/' })
    NProgress.done()
    return
  }

  // 4. 检查是否已获取用户信息并生成路由
  const hasRoles = userStore.roles && userStore.roles.length > 0
  const hasRoutes = permissionStore.isRoutesGenerated && dynamicRoutesAdded

  if (hasRoles && hasRoutes) {
    // 已有用户信息和路由
    // 检查路由是否存在（处理直接输入URL的情况）
    if (to.matched.length === 0) {
      // 路由不匹配，跳转404
      next('/404')
      return
    }

    // 路由已存在，直接放行
    // 使用 next() 而不是 next({ ...to, replace: true }) 避免不必要的重新渲染
    next()
    return
  }

  // 5. 首次进入，需要获取用户信息并生成路由
  try {
    // 获取用户信息
    if (!hasRoles) {
      await userStore.getInfo()
    }

    // 生成动态路由
    console.log('[Router] 开始生成动态路由...')
    const accessRoutes = await permissionStore.generateRoutes(userStore.permissions)
    console.log('[Router] 生成的路由:', accessRoutes.length, accessRoutes.map(r => ({ path: r.path, name: r.name, children: r.children?.length || 0 })))

    // 动态添加路由
    accessRoutes.forEach(route => {
      router.addRoute(route)
      console.log('[Router] 添加路由:', route.path, route.name)
      // 打印子路由信息
      if (route.children && route.children.length > 0) {
        console.log('[Router]   子路由:', route.children.map(c => ({ path: c.path, name: c.name, component: c.component?.name || 'async' })))
      }
    })

    // 添加404通配路由（必须在最后添加）
    router.addRoute({
      path: '/:pathMatch(.*)*',
      redirect: '/404',
      meta: { hidden: true }
    })

    // 标记动态路由已添加
    dynamicRoutesAdded = true

    console.log('[Router] 动态路由注册完成，数量:', accessRoutes.length)
    console.log('[Router] permissionStore.routes:', permissionStore.routes.length)

    // 检查是否是页面刷新场景（从首页或空白页跳转）
    const isPageRefresh = from.path === '/' || from.name === undefined || from.matched.length === 0

    if (isPageRefresh) {
      // 页面刷新：需要重新导航以确保嵌套路由能被正确解析
      console.log('[Router] 检测到页面刷新，重新导航:', to.path)
      next({ ...to, replace: true })
    } else {
      // 菜单切换：路由已存在，直接放行避免不必要的刷新
      console.log('[Router] 菜单切换，直接放行')
      next()
    }

  } catch (error) {
    console.error('[Router] 路由生成失败:', error)

    // 清除token并跳转登录页
    await userStore.resetToken()
    permissionStore.resetPermission()
    dynamicRoutesAdded = false

    next({ path: '/login', query: { redirect: to.fullPath } })
    NProgress.done()
  }
})

/**
 * 全局后置钩子
 */
router.afterEach((to, from) => {
  // 结束进度条
  NProgress.done()
})

/**
 * 路由错误处理
 */
router.onError((error) => {
  console.error('[Router] 路由错误:', error)
  NProgress.done()
})

/**
 * 重置路由
 * 用于退出登录时清除动态添加的路由
 */
export function resetRouter() {
  const permissionStore = usePermissionStore()

  // 移除所有动态添加的路由
  permissionStore.routes.forEach(route => {
    if (route.name && router.hasRoute(route.name)) {
      router.removeRoute(route.name)
    }
  })

  // 重置标记
  dynamicRoutesAdded = false

  console.debug('[Router] 路由已重置')
}

export default router
