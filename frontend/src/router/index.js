import { createRouter, createWebHistory } from 'vue-router'
import { nextTick } from 'vue'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import Layout from '@/layouts/index.vue'
import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'

// 静态路由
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
    hidden: true
  },
  {
    path: '/404',
    name: '404',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '404', hidden: true }
  },
  {
    path: '/401',
    name: '401',
    component: () => import('@/views/error/401.vue'),
    meta: { title: '401', hidden: true }
  }
]

// 动态路由
export const asyncRoutes = [
  {
    path: '/system',
    component: Layout,
    redirect: '/system/user',
    meta: { title: '系统管理', icon: 'Setting' },
    children: [
      {
        path: 'user',
        name: 'User',
        component: () => import('@/views/system/user/index.vue'),
        meta: { title: '用户管理', icon: 'User' }
      },
      {
        path: 'role',
        name: 'Role',
        component: () => import('@/views/system/role/index.vue'),
        meta: { title: '角色管理', icon: 'UserFilled' }
      },
      {
        path: 'menu',
        name: 'Menu',
        component: () => import('@/views/system/menu/index.vue'),
        meta: { title: '菜单管理', icon: 'Menu' }
      },
      {
        path: 'dept',
        name: 'Dept',
        component: () => import('@/views/system/dept/index.vue'),
        meta: { title: '部门管理', icon: 'OfficeBuilding' }
      },
      {
        path: 'permission-assign',
        name: 'PermissionAssign',
        component: () => import('@/views/system/permission-assign/index.vue'),
        meta: { title: '权限分配', icon: 'Key' }
      },
      {
        path: 'permission-matrix',
        name: 'PermissionMatrix',
        component: () => import('@/views/system/permission-matrix/index.vue'),
        meta: { title: '权限矩阵配置', icon: 'Grid' }
      },
      {
        path: 'logs',
        name: 'Logs',
        component: () => import('@/views/system/logs/index.vue'),
        meta: { title: '操作日志', icon: 'Document' }
      }
    ]
  },
  {
    path: '/asset',
    component: Layout,
    redirect: '/asset/shop',
    meta: { title: '资产管理', icon: 'House' },
    children: [
      {
        path: 'shop',
        name: 'Shop',
        component: () => import('@/views/asset/shop/index.vue'),
        meta: { title: '铺位管理', icon: 'Shop' }
      },
      {
        path: 'advertising',
        name: 'Advertising',
        component: () => import('@/views/asset/advertising/index.vue'),
        meta: { title: '广告位管理', icon: 'VideoCamera' }
      },
      {
        path: 'shared-space',
        name: 'SharedSpace',
        component: () => import('@/views/asset/shared-space/index.vue'),
        meta: { title: '共享空间', icon: 'Place' }
      }
    ]
  },
  {
    path: '/merchant',
    component: Layout,
    redirect: '/merchant/brand',
    meta: { title: '招商管理', icon: 'TrendCharts' },
    children: [
      {
        path: 'brand',
        name: 'Brand',
        component: () => import('@/views/merchant/brand/index.vue'),
        meta: { title: '品牌管理', icon: 'Star' }
      },
      {
        path: 'info',
        name: 'MerchantInfo',
        component: () => import('@/views/merchant/info/index.vue'),
        meta: { title: '商户管理', icon: 'Avatar' }
      },
      {
        path: 'policy',
        name: 'Policy',
        component: () => import('@/views/merchant/policy/index.vue'),
        meta: { title: '招商政策', icon: 'Document' }
      }
    ]
  },
  {
    path: '/contract',
    component: Layout,
    redirect: '/contract/rent',
    meta: { title: '合同管理', icon: 'Document' },
    children: [
      {
        path: 'rent',
        name: 'RentContract',
        component: () => import('@/views/contract/rent/index.vue'),
        meta: { title: '租赁合同', icon: 'Files' }
      }
    ]
  },
  {
    path: '/operation',
    component: Layout,
    redirect: '/operation/site',
    meta: { title: '营运管理', icon: 'Monitor' },
    children: [
      {
        path: 'site',
        name: 'Site',
        component: () => import('@/views/operation/site/index.vue'),
        meta: { title: '现场管理', icon: 'Management' }
      }
    ]
  },
  {
    path: '/payment',
    component: Layout,
    redirect: '/payment/bill',
    meta: { title: '缴费管理', icon: 'Money' },
    children: [
      {
        path: 'bill',
        name: 'Bill',
        component: () => import('@/views/payment/bill/index.vue'),
        meta: { title: '账单管理', icon: 'Ticket' }
      }
    ]
  },
  {
    path: '/energy',
    component: Layout,
    redirect: '/energy/device',
    meta: { title: '能源计量', icon: 'Lightning' },
    children: [
      {
        path: 'device',
        name: 'EnergyDevice',
        component: () => import('@/views/energy/device/index.vue'),
        meta: { title: '设备管理', icon: 'Cpu' }
      }
    ]
  },
  {
    path: '/report',
    component: Layout,
    redirect: '/report/dashboard',
    meta: { title: '报表查询', icon: 'DataAnalysis' },
    children: [
      {
        path: 'dashboard',
        name: 'ReportDashboard',
        component: () => import('@/views/report/dashboard/index.vue'),
        meta: { title: '总经理驾驶舱', icon: 'DataBoard' }
      }
    ]
  },
  // 404页面必须放在最后
  { path: '/:pathMatch(.*)*', redirect: '/404', hidden: true }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: constantRoutes,
  scrollBehavior: () => ({ left: 0, top: 0 })
})

// 全局前置守卫
router.beforeEach(async (to, from, next) => {
  console.debug('=== Router guard start ===')
  console.debug('Router guard - 目标路径:', to.path, to.name)
  console.debug('Router guard - 来源路径:', from.path)

  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  // 显示进度条
  NProgress.start()

  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - 购物中心运营管理系统` : '购物中心运营管理系统'

  // 白名单路由
  const whiteList = ['/login', '/404', '/401']
  if (whiteList.includes(to.path)) {
    console.debug('Router guard - 白名单路由，直接通过:', to.path)
    next()
    return
  }

  // 获取用户信息
  const hasToken = userStore.token
  console.debug('Router guard - Token状态:', !!hasToken)

  if (hasToken) {
    if (to.path === '/login') {
      console.debug('Router guard - 已登录用户访问登录页，重定向到首页')
      next({ path: '/' })
    } else {
      try {
        // 判断是否已获取用户信息
        const hasRoles = userStore.roles && userStore.roles.length > 0
        console.debug('Router guard - 用户角色状态:', hasRoles, userStore.roles)

        if (hasRoles) {
          console.debug('Router guard - 已有用户信息，直接通过')
          next()
        } else {
          console.debug('Router guard - 需要获取用户信息')
          // 获取用户信息
          await userStore.getInfo()
          console.debug('Router guard - 获取用户信息成功，角色:', userStore.roles, '权限:', userStore.permissions)

          // 生成可访问的路由表
          const accessRoutes = await permissionStore.generateRoutes(userStore.permissions)
          console.debug('Router guard - 生成的路由数量:', accessRoutes.length)

          // 检查路由是否已经添加，避免重复添加
          const existingRouteNames = router.getRoutes().map(r => r.name)
          const newRoutes = accessRoutes.filter(route =>
            !existingRouteNames.includes(route.name) && route.name
          )

          if (newRoutes.length > 0) {
            console.debug('Router guard - 添加新路由数量:', newRoutes.length)
            // 动态添加可访问路由
            newRoutes.forEach(route => {
              console.debug('Router guard - 添加路由:', route.path, route.name)
              try {
                router.addRoute(route)
              } catch (error) {
                console.warn('Router guard - 添加路由失败:', route.path, error)
              }
            })
          }

          console.debug('Router guard - 路由添加完成，准备跳转到:', to.path)

          // 使用nextTick确保路由注册完成后再跳转
          await nextTick()

          // 检查目标路由是否存在，如果不存在则跳转到首页
          const hasRoute = router.hasRoute(to.name)
          const matchedRoute = router.resolve(to.path)
          console.debug('Router guard - 路由检查 - hasRoute:', hasRoute, 'matchedRoute.length:', matchedRoute.matched.length)

          if (hasRoute || matchedRoute.matched.length > 0) {
            console.debug('Router guard - 路由存在，跳转到目标页面:', to.path)
            next({ ...to, replace: true })
          } else {
            console.warn('Router guard - 路由不存在，跳转到首页:', to.path, '-> /dashboard')
            next({ path: '/dashboard', replace: true })
          }
        }
      } catch (error) {
        console.error('Router guard - 处理用户信息失败:', error)
        // 移除token并跳转登录页
        await userStore.resetToken()
        permissionStore.resetPermission()
        next(`/login?redirect=${to.path}`)
        NProgress.done()
      }
    }
  } else {
    console.debug('Router guard - 无Token，跳转到登录页')
    // 没有token
    next(`/login?redirect=${to.path}`)
    NProgress.done()
  }

  console.debug('=== Router guard end ===')
})

// 全局后置钩子
router.afterEach(() => {
  // 结束进度条
  NProgress.done()
})

export default router