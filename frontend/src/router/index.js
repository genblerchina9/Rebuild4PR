import { createRouter, createWebHistory } from 'vue-router'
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
    redirect: '/asset/index',
    meta: { title: '资产管理', icon: 'House' },
    children: [
      {
        path: 'index',
        name: 'AssetManage',
        component: () => import('@/views/asset/index.vue'),
        meta: { title: '资产管理', icon: 'House' }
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
  {
    path: '/workflow',
    component: Layout,
    redirect: '/workflow/todo',
    meta: { title: '工作流程', icon: 'Finished' },
    children: [
      {
        path: 'todo',
        name: 'WorkflowTodo',
        component: () => import('@/views/workflow/todo/index.vue'),
        meta: { title: '待办任务', icon: 'Bell' }
      },
      {
        path: 'done',
        name: 'WorkflowDone',
        component: () => import('@/views/workflow/done/index.vue'),
        meta: { title: '已办任务', icon: 'Finished' }
      },
      {
        path: 'initiated',
        name: 'WorkflowInitiated',
        component: () => import('@/views/workflow/initiated/index.vue'),
        meta: { title: '我发起的', icon: 'Promotion' }
      },
      {
        path: 'definition',
        name: 'WorkflowDefinition',
        component: () => import('@/views/workflow/definition/index.vue'),
        meta: { title: '流程定义', icon: 'Setting' }
      }
    ]
  },
  {
    path: '/mall',
    component: Layout,
    redirect: '/mall/overview',
    meta: { title: '购物中心', icon: 'Shop' },
    children: [
      {
        path: 'overview',
        name: 'MallOverview',
        component: () => import('@/views/mall/overview/index.vue'),
        meta: { title: '中心概览', icon: 'House' }
      },
      {
        path: 'floors',
        name: 'MallFloors',
        component: () => import('@/views/mall/floors/index.vue'),
        meta: { title: '楼层管理', icon: 'OfficeBuilding' }
      },
      {
        path: 'shops',
        name: 'MallShops',
        component: () => import('@/views/mall/shops/index.vue'),
        meta: { title: '商铺管理', icon: 'Grid' }
      }
    ]
  },
  {
    path: '/tenant',
    component: Layout,
    redirect: '/tenant/contracts',
    meta: { title: '租户管理', icon: 'Avatar' },
    children: [
      {
        path: 'contracts',
        name: 'TenantContracts',
        component: () => import('@/views/tenant/contracts/index.vue'),
        meta: { title: '租户合同', icon: 'Document' }
      },
      {
        path: 'payments',
        name: 'TenantPayments',
        component: () => import('@/views/tenant/payments/index.vue'),
        meta: { title: '租户缴费', icon: 'Money' }
      }
    ]
  },
  {
    path: '/marketing',
    component: Layout,
    redirect: '/marketing/campaigns',
    meta: { title: '营销管理', icon: 'Promotion' },
    children: [
      {
        path: 'campaigns',
        name: 'MarketingCampaigns',
        component: () => import('@/views/marketing/campaigns/index.vue'),
        meta: { title: '营销活动', icon: 'Present' }
      },
      {
        path: 'coupons',
        name: 'MarketingCoupons',
        component: () => import('@/views/marketing/coupons/index.vue'),
        meta: { title: '优惠券管理', icon: 'Ticket' }
      }
    ]
  },
  {
    path: '/reports',
    component: Layout,
    redirect: '/reports/sales',
    meta: { title: '数据报表', icon: 'Histogram' },
    children: [
      {
        path: 'sales',
        name: 'ReportsSales',
        component: () => import('@/views/reports/sales/index.vue'),
        meta: { title: '销售报表', icon: 'TrendCharts' }
      },
      {
        path: 'traffic',
        name: 'ReportsTraffic',
        component: () => import('@/views/reports/traffic/index.vue'),
        meta: { title: '客流报表', icon: 'User' }
      }
    ]
  },
  // 404页面必须放在最后
  { path: '/:pathMatch(.*)*', redirect: '/404', hidden: true }
]

// 合并所有路由 - 静态路由 + 业务路由
const allRoutes = [...constantRoutes, ...asyncRoutes]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: allRoutes,
  scrollBehavior: () => ({ left: 0, top: 0 })
})

// 全局前置守卫 - 简化版：路由已静态注册，只做权限检查
router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  // 显示进度条
  NProgress.start()

  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - 购物中心运营管理系统` : '购物中心运营管理系统'

  // 白名单路由 - 无需登录即可访问
  const whiteList = ['/login', '/404', '/401']
  if (whiteList.includes(to.path)) {
    next()
    return
  }

  // 检查是否有Token
  const hasToken = userStore.token
  if (!hasToken) {
    // 没有token，跳转登录页
    next(`/login?redirect=${to.path}`)
    NProgress.done()
    return
  }

  // 已登录用户访问登录页，重定向到首页
  if (to.path === '/login') {
    next({ path: '/' })
    return
  }

  // 检查是否已获取用户信息
  const hasRoles = userStore.roles && userStore.roles.length > 0
  if (hasRoles) {
    // 已有用户信息，直接放行
    next()
  } else {
    try {
      // 获取用户信息
      await userStore.getInfo()
      // 生成菜单数据（用于侧边栏显示，不再动态添加路由）
      await permissionStore.generateRoutes(userStore.permissions)
      // 重新导航以确保用户信息已加载
      next({ ...to, replace: true })
    } catch (error) {
      console.error('获取用户信息失败:', error)
      // 移除token并跳转登录页
      await userStore.resetToken()
      permissionStore.resetPermission()
      next(`/login?redirect=${to.path}`)
      NProgress.done()
    }
  }
})

// 全局后置钩子
router.afterEach(() => {
  // 结束进度条
  NProgress.done()
})

export default router