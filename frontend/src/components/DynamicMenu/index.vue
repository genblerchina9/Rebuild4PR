<template>
  <!-- 动态生成的菜单 - 不使用包装div以保持Element Plus折叠功能正常 -->
  <template v-for="menu in menuList" :key="menu.path">
    <!-- 有子菜单的情况 -->
    <el-sub-menu v-if="menu.children && menu.children.length > 0" :index="getMenuIndex(menu)">
      <template #title>
        <el-icon v-if="menu.meta?.icon">
          <component :is="getIconComponent(menu.meta.icon)" />
        </el-icon>
        <span>{{ menu.meta?.title }}</span>
      </template>
      <!-- 递归渲染子菜单，传递父路径 -->
      <dynamic-menu :menu-list="menu.children" :parent-path="getChildParentPath(menu)" />
    </el-sub-menu>

    <!-- 没有子菜单的菜单项 -->
    <el-menu-item v-else :index="getMenuIndex(menu)">
      <el-icon v-if="menu.meta?.icon">
        <component :is="getIconComponent(menu.meta.icon)" />
      </el-icon>
      <template #title>
        {{ menu.meta?.title }}
      </template>
    </el-menu-item>
  </template>
</template>

<script setup>
import { computed } from 'vue'
import { usePermissionStore } from '@/stores/permission'

// 定义props
const props = defineProps({
  menuList: {
    type: Array,
    default: () => []
  },
  // 父路径，用于计算子菜单的完整路径
  parentPath: {
    type: String,
    default: ''
  }
})

// 使用权限store获取动态路由
const permissionStore = usePermissionStore()

// 图标映射表
const iconMap = {
  'House': 'House',
  'OfficeBuilding': 'OfficeBuilding',
  'DataAnalysis': 'DataAnalysis',
  'Grid': 'Grid',
  'Shop': 'Shop',
  'User': 'User',
  'Document': 'Document',
  'Money': 'Money',
  'Promotion': 'Promotion',
  'Bell': 'Bell',
  'Ticket': 'Ticket',
  'TrendCharts': 'TrendCharts',
  'Histogram': 'Histogram',
  'UserFilled': 'UserFilled',
  'Setting': 'Setting',
  'Lock': 'Lock',
  'Menu': 'Menu',
  'system': 'Setting',
  'user': 'UserFilled',
  'peoples': 'UserFilled',
  'tree-table': 'Menu',
  'tree': 'OfficeBuilding',
  'build': 'OfficeBuilding',
  'list': 'Document',
  'component': 'Grid',
  'video': 'VideoPlay',
  'example': 'OfficeBuilding',
  'edit': 'Edit',
  'people': 'UserFilled',
  'guide': 'Guide',
  'documentation': 'Document',
  'form': 'Document',
  'monitor': 'Monitor',
  'chart': 'Histogram',
  'dashboard': 'DataBoard'
}

// 根据图标名称获取图标组件
const getIconComponent = (iconName) => {
  // 先尝试直接使用图标名称
  if (iconMap[iconName]) {
    return iconMap[iconName]
  }

  // 如果没有找到，返回默认图标
  return 'Menu'
}

// 获取菜单的完整路径用于导航
const getMenuIndex = (menu) => {
  // 如果path已经是绝对路径，直接使用
  if (menu.path && menu.path.startsWith('/')) {
    return menu.path
  }
  // 否则拼接父路径
  if (props.parentPath) {
    return `${props.parentPath}/${menu.path}`
  }
  return menu.path || ''
}

// 获取子菜单的父路径
const getChildParentPath = (menu) => {
  if (menu.path && menu.path.startsWith('/')) {
    return menu.path
  }
  if (props.parentPath) {
    return `${props.parentPath}/${menu.path}`
  }
  return menu.path || ''
}

// 过滤掉隐藏的菜单项
const filterHiddenRoutes = (routes) => {
  return routes.filter(route => !route.hidden && !route.meta?.hidden)
}

// 如果没有传入菜单列表，则使用permission store中的动态路由
const menuList = computed(() => {
  if (props.menuList && props.menuList.length > 0) {
    console.log('[DynamicMenu] 使用props.menuList:', props.menuList.length)
    return filterHiddenRoutes(props.menuList)
  }
  // 使用动态生成的路由列表
  const storeRoutes = permissionStore.routes || []
  const filtered = filterHiddenRoutes(storeRoutes)
  console.log('[DynamicMenu] 使用permissionStore.routes:', storeRoutes.length, '过滤后:', filtered.length)
  if (storeRoutes.length > 0 && filtered.length === 0) {
    console.log('[DynamicMenu] 所有路由被过滤，原始数据:', storeRoutes.map(r => ({ path: r.path, hidden: r.hidden, metaHidden: r.meta?.hidden })))
  }
  return filtered
})
</script>

<script>
export default {
  name: 'DynamicMenu'
}
</script>

<style lang="scss" scoped>
// 组件样式可以继承父组件的菜单样式
</style>