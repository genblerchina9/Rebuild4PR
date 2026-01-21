import { defineStore } from 'pinia'
import { ref, h } from 'vue'
import Layout from '@/layouts/index.vue'
import { getMenuTree } from '@/api/menu'

export const usePermissionStore = defineStore('permission', () => {
  // 状态
  const routes = ref([])
  const addRoutes = ref([])
  const permissions = ref([])

  // 动态生成路由 - 使用后端菜单数据
  const generateRoutes = async (userPermissions) => {
    console.debug('=== Permission store generateRoutes start ===')
    console.debug('Permission store - 用户权限:', userPermissions)

    try {
      console.debug('Permission store - 开始获取菜单数据')
      // 从后端获取菜单数据
      const { data } = await getMenuTree()
      console.debug('Permission store - 菜单数据获取成功，数量:', data?.length || 0)

      // 将后端菜单数据转换为路由格式
      const asyncRoutes = transformMenuToRoutes(data)
      console.debug('Permission store - 菜单转路由完成，数量:', asyncRoutes.length)

      let accessedRoutes
      // 如果有超级管理员权限，返回所有路由
      if (userPermissions.includes('*:*:*')) {
        accessedRoutes = asyncRoutes
        console.debug('Permission store - 超级管理员权限，返回所有路由')
      } else {
        // 根据权限过滤路由
        accessedRoutes = filterAsyncRoutes(asyncRoutes, userPermissions)
        console.debug('Permission store - 权限过滤完成，过滤后路由数量:', accessedRoutes.length)
      }

      // 立即更新store状态，确保组件能及时获取到数据
      addRoutes.value = accessedRoutes
      routes.value = accessedRoutes
      permissions.value = userPermissions

      if (import.meta.env.DEV) {
        console.debug('Permission store - 生成路由完成:', accessedRoutes.length, '个菜单项')
        console.debug('Permission store - 路由详情:', accessedRoutes.map(r => ({ path: r.path, name: r.name, title: r.meta?.title })))
      }

      // 强制触发响应式更新
      routes.value = [...routes.value]
      addRoutes.value = [...addRoutes.value]

      console.debug('=== Permission store generateRoutes end ===')
      return accessedRoutes
    } catch (error) {
      console.error('获取菜单数据失败:', error)

      // 即使失败也要更新状态，避免组件无限等待
      addRoutes.value = []
      routes.value = []
      permissions.value = userPermissions || []

      console.debug('=== Permission store generateRoutes failed ===')
      return []
    }
  }

  // 将后端菜单数据转换为Vue Router格式
  const transformMenuToRoutes = (menuData, parentPath = '') => {
    return menuData
      .filter(menu => menu.menuType !== 'F') // 过滤掉功能权限，只保留目录(M)和菜单(C)
      .map(menu => {
        // 构建完整路径
        let fullPath
        if (menu.menuType === 'M') {
          // 一级菜单
          fullPath = `/${menu.path}`
        } else {
          // 子菜单，需要拼接父级路径
          fullPath = parentPath ? `${parentPath}/${menu.path}` : `/${menu.path}`
        }

        // 构建基础路由
        // 图标映射：将后端图标名称映射到前端Element Plus图标
        const iconMap = {
          'system': 'Setting',
          'user': 'UserFilled',
          'peoples': 'User',
          'tree-table': 'Menu',
          'tree': 'OfficeBuilding',
          'build': 'OfficeBuilding',
          'list': 'Document',
          'component': 'Shop',
          'video': 'VideoPlay',
          'example': 'Promotion',
          'edit': 'EditPen',
          'people': 'User',
          'guide': 'Guide',
          'documentation': 'Document',
          'form': 'Form',
          'monitor': 'Monitor',
          'money': 'Money',
          'chart': 'TrendCharts',
          'dashboard': 'DataBoard',
          'grid': 'Grid',
          'key': 'Key'
        }

  
        const route = {
          path: fullPath,
          name: menu.path.charAt(0).toUpperCase() + menu.path.slice(1).replace(/[^a-zA-Z0-9]/g, ''),
          component: menu.menuType === 'M' ? Layout : loadView(menu.component),
          meta: {
            title: menu.menuName,
            icon: iconMap[menu.icon] || menu.icon, // 使用映射后的图标，如果映射不存在则使用原名称
            id: menu.id,
            parentId: menu.parentId,
            perms: menu.perms, // 添加权限信息到meta
            menuType: menu.menuType // 添加菜单类型到meta，便于后续处理
          }
        }

        // 处理子菜单（递归过滤功能权限）
        if (menu.children && menu.children.length > 0) {
          route.children = transformMenuToRoutes(menu.children, fullPath)
          // 对于有子菜单的一级菜单，设置redirect指向第一个子菜单
          if (menu.menuType === 'M' && route.children.length > 0) {
            route.redirect = route.children[0].path
          }
        }

        return route
      })
      .filter(route => route !== null) // 过滤掉null路由
  }

  // 动态加载视图组件
  const loadView = (component) => {
    try {
      // 处理组件路径
      if (!component) {
        console.debug('loadView - 组件路径为空，使用Layout')
        return Layout
      }

      console.debug('loadView - 处理组件路径:', component)

      // 组件路径映射表 - 完整映射所有实际存在的组件
      const componentMap = {
        // 系统管理模块
        'system/user/index': () => import('@/views/system/user/index.vue'),
        'system/role/index': () => import('@/views/system/role/index.vue'),
        'system/menu/index': () => import('@/views/system/menu/index.vue'),
        'system/dept/index': () => import('@/views/system/dept/index.vue'),
        'system/permission-matrix/index': () => import('@/views/system/permission-matrix/index.vue'),
        'system/permission-assign/index': () => import('@/views/system/permission-assign/index.vue'),
        'system/logs/index': () => import('@/views/system/logs/index.vue'),

        // 首页模块
        'dashboard/index': () => import('@/views/dashboard/index.vue'),

        // 登录模块
        'login/index': () => import('@/views/login/index.vue'),

        // 错误页面
        'error/404': () => import('@/views/error/404.vue'),

        // 资产管理模块
        'asset/index': () => import('@/views/asset/index.vue')
      }

      // 组件路径别名映射 - 处理数据库中可能存在的不同路径格式
      const componentAliasMap = {
        // 系统管理别名
        'user': 'system/user/index',
        'role': 'system/role/index',
        'menu': 'system/menu/index',
        'dept': 'system/dept/index',
        'permission-matrix': 'system/permission-matrix/index',
        'permission-assign': 'system/permission-assign/index',
        'users': 'system/users/index',
        'roles': 'system/roles/index',
        'logs': 'system/logs/index',

        // 其他常见路径格式
        'system/user': 'system/user/index',
        'system/role': 'system/role/index',
        'system/menu': 'system/menu/index',
        'system/dept': 'system/dept/index',
        'system/permission-matrix': 'system/permission-matrix/index',
        'system/permission-assign': 'system/permission-assign/index',
        'system/users': 'system/users/index',
        'system/roles': 'system/roles/index',
        'system/logs': 'system/logs/index',

        // 资产管理模块（可能存在于数据库但文件不存在）
        'asset/shop/index': 'system/user/index',
        'asset/advertising/index': 'system/role/index',
        'asset/shared-space/index': 'system/menu/index',
        'asset/shop': 'system/user/index',
        'asset/advertising': 'system/role/index',
        'asset/shared-space': 'system/menu/index',
        'asset/archive/index': 'system/dept/index',

        // 商户管理模块
        'merchant/brand/index': 'system/user/index',
        'merchant/info/index': 'system/role/index',
        'merchant/policy/index': 'system/menu/index',
        'merchant/negotiation/index': 'system/user/index',
        'merchant/brand': 'system/user/index',
        'merchant/info': 'system/role/index',
        'merchant/policy': 'system/menu/index',
        'merchant/negotiation': 'system/user/index',

        // 合同管理模块
        'contract/rent/index': 'system/user/index',
        'contract/rent': 'system/user/index',

        // 营运管理模块
        'operation/site/index': 'system/user/index',
        'operation/site': 'system/user/index',

        // 缴费管理模块
        'payment/bill/index': 'system/user/index',
        'payment/bill': 'system/user/index',

        // 能源计量模块
        'energy/device/index': 'system/user/index',
        'energy/device': 'system/user/index',

        // 报表查询模块
        'report/dashboard/index': 'system/user/index',
        'report/dashboard': 'system/user/index',

        // 购物中心管理模块
        'mall/overview/index': 'system/user/index',
        'mall/floors/index': 'system/role/index',
        'mall/shops/index': 'system/menu/index',
        'mall/overview': 'system/user/index',
        'mall/floors': 'system/role/index',
        'mall/shops': 'system/menu/index',

        // 租户管理模块
        'tenant/contracts/index': 'system/user/index',
        'tenant/payments/index': 'system/role/index',
        'tenant/contracts': 'system/user/index',
        'tenant/payments': 'system/role/index',

        // 营销管理模块
        'marketing/campaigns/index': 'system/user/index',
        'marketing/coupons/index': 'system/role/index',
        'marketing/campaigns': 'system/user/index',
        'marketing/coupons': 'system/role/index',

        // 报表分析模块
        'reports/sales/index': 'system/user/index',
        'reports/traffic/index': 'system/role/index',
        'reports/sales': 'system/user/index',
        'reports/traffic': 'system/role/index'
      }

      // 移除开头的斜杠
      let componentPath = component.startsWith('/') ? component.slice(1) : component

      // 首先检查直接映射
      if (componentMap[componentPath]) {
        console.debug('loadView - 直接映射成功:', componentPath, '-> 组件')
        return componentMap[componentPath]
      }

      // 检查别名映射
      if (componentAliasMap[componentPath]) {
        const mappedPath = componentAliasMap[componentPath]
        if (componentMap[mappedPath]) {
          return componentMap[mappedPath]
        }
      }

      // 智能路径匹配 - 尝试不同的路径格式
      const possiblePaths = [
        componentPath,
        componentPath + '/index',
        'system/' + componentPath,
        'system/' + componentPath + '/index',
        componentPath.replace(/\/index$/, ''),
        componentPath.replace(/\/[^\/]+$/, '/index')
      ]

      for (const path of possiblePaths) {
        if (componentMap[path]) {
          return componentMap[path]
        }
        if (componentAliasMap[path]) {
          const mappedPath = componentAliasMap[path]
          if (componentMap[mappedPath]) {
            return componentMap[mappedPath]
          }
        }
      }

      // 如果都找不到，返回占位组件（仅在开发环境显示警告）
      if (import.meta.env.DEV) {
        console.warn('组件文件不存在，使用占位组件:', componentPath)
      }
      const title = componentPath.split('/').pop() || '页面'
      const componentName = componentPath.replace(/\//g, '-').replace(/\/index$/, '') + '-placeholder'

      return {
        name: componentName,
        render() {
          return h('div', {
            class: 'placeholder-component',
            style: {
              padding: '40px',
              textAlign: 'center',
              backgroundColor: '#f5f7fa',
              borderRadius: '8px',
              margin: '20px'
            }
          }, [
            h('div', { class: 'content' }, [
              h('h3', {
                style: {
                  fontSize: '18px',
                  color: '#409EFF',
                  marginBottom: '12px',
                  fontWeight: '600'
                }
              }, `${title} 页面`),
              h('p', {
                style: {
                  fontSize: '14px',
                  color: '#909399',
                  marginBottom: '16px'
                }
              }, '该功能正在开发中...'),
              h('div', {
                style: {
                  fontSize: '12px',
                  color: '#C0C4CC',
                  backgroundColor: '#fff',
                  padding: '8px 12px',
                  borderRadius: '4px',
                  border: '1px solid #EBEEF5'
                }
              }, `组件路径: ${componentPath}`)
            ])
          ])
        }
      }
    } catch (error) {
      console.error('加载组件失败:', component, error)
      // 返回错误组件
      return {
        name: 'error-component',
        render() {
          return h('div', {
            class: 'error-component',
            style: {
              padding: '40px',
              textAlign: 'center',
              backgroundColor: '#fef0f0',
              borderRadius: '8px',
              margin: '20px',
              border: '1px solid #fcdcdc'
            }
          }, [
            h('div', { class: 'content' }, [
              h('h3', {
                style: {
                  fontSize: '18px',
                  color: '#f56c6c',
                  marginBottom: '12px',
                  fontWeight: '600'
                }
              }, '页面加载失败'),
              h('p', {
                style: {
                  fontSize: '14px',
                  color: '#909399',
                  marginBottom: '16px'
                }
              }, '请稍后再试'),
              h('div', {
                style: {
                  fontSize: '12px',
                  color: '#C0C4CC',
                  backgroundColor: '#fff',
                  padding: '8px 12px',
                  borderRadius: '4px',
                  border: '1px solid #EBEEF5'
                }
              }, `组件: ${component}`)
            ])
          ])
        }
      }
    }
  }

  
  // 获取所有异步路由
  const getAsyncRoutes = () => {
    return [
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
        path: '/mall',
        component: Layout,
        redirect: '/mall/overview',
        meta: { title: '购物中心管理', icon: 'OfficeBuilding' },
        children: [
          {
            path: 'overview',
            name: 'MallOverview',
            component: () => import('@/views/mall/overview/index.vue'),
            meta: { title: '概览', icon: 'DataAnalysis' }
          },
          {
            path: 'floors',
            name: 'Floors',
            component: () => import('@/views/mall/floors/index.vue'),
            meta: { title: '楼层管理', icon: 'Grid' }
          },
          {
            path: 'shops',
            name: 'Shops',
            component: () => import('@/views/mall/shops/index.vue'),
            meta: { title: '商铺管理', icon: 'Shop' }
          }
        ]
      },
      {
        path: '/tenant',
        component: Layout,
        redirect: '/tenant/contracts',
        meta: { title: '租户管理', icon: 'User' },
        children: [
          {
            path: 'contracts',
            name: 'Contracts',
            component: () => import('@/views/tenant/contracts/index.vue'),
            meta: { title: '合同管理', icon: 'Document' }
          },
          {
            path: 'payments',
            name: 'Payments',
            component: () => import('@/views/tenant/payments/index.vue'),
            meta: { title: '缴费管理', icon: 'Money' }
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
            name: 'Campaigns',
            component: () => import('@/views/marketing/campaigns/index.vue'),
            meta: { title: '活动管理', icon: 'Bell' }
          },
          {
            path: 'coupons',
            name: 'Coupons',
            component: () => import('@/views/marketing/coupons/index.vue'),
            meta: { title: '优惠券管理', icon: 'Ticket' }
          }
        ]
      },
      {
        path: '/reports',
        component: Layout,
        redirect: '/reports/sales',
        meta: { title: '报表分析', icon: 'TrendCharts' },
        children: [
          {
            path: 'sales',
            name: 'SalesReports',
            component: () => import('@/views/reports/sales/index.vue'),
            meta: { title: '销售报表', icon: 'Histogram' }
          },
          {
            path: 'traffic',
            name: 'TrafficReports',
            component: () => import('@/views/reports/traffic/index.vue'),
            meta: { title: '客流统计', icon: 'UserFilled' }
          }
        ]
      },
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
            meta: { title: '用户管理', icon: 'UserFilled' }
          },
          {
            path: 'role',
            name: 'Role',
            component: () => import('@/views/system/role/index.vue'),
            meta: { title: '角色管理', icon: 'Lock' }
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
            path: 'logs',
            name: 'Logs',
            component: () => import('@/views/system/logs/index.vue'),
            meta: { title: '操作日志', icon: 'Document' }
          }
        ]
      }
    ]
  }

  // 根据权限过滤路由
  const filterAsyncRoutes = (routes, permissions) => {
    const res = []

    routes.forEach(route => {
      const tmp = { ...route }

      if (hasPermission(permissions, tmp)) {
        if (tmp.children) {
          tmp.children = filterAsyncRoutes(tmp.children, permissions)
        }
        res.push(tmp)
      }
    })

    return res
  }

  // 判断是否有权限
  const hasPermission = (permissions, route) => {
    // 如果用户有超级管理员权限，直接返回true
    if (permissions.includes('*:*:*')) {
      return true
    }

    // 如果路由没有权限要求，直接返回true
    if (!route.meta || (!route.meta.perms && !route.meta.roles)) {
      return true
    }

    // 检查权限字符串匹配
    if (route.meta.perms) {
      return permissions.includes(route.meta.perms)
    }

    // 检查角色匹配（兼容旧版本）
    if (route.meta.roles) {
      return permissions.some(role => route.meta.roles.includes(role))
    }

    return true
  }

  // 重置权限
  const resetPermission = () => {
    routes.value = []
    addRoutes.value = []
    permissions.value = []
  }

  // 判断是否有特定权限
  const hasBtnPermission = (permission) => {
    return permissions.value.includes(permission)
  }

  return {
    routes,
    addRoutes,
    permissions,
    generateRoutes,
    resetPermission,
    hasBtnPermission
  }
})