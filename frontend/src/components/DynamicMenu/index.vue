<template>
  <div>
    <!-- 动态生成的菜单 -->
    <template v-for="menu in menuList" :key="menu.path">
      <!-- 有子菜单的情况 -->
      <el-sub-menu v-if="menu.children && menu.children.length > 0" :index="menu.path">
        <template #title>
          <el-icon v-if="menu.meta?.icon">
            <component :is="getIconComponent(menu.meta.icon)" />
          </el-icon>
          <span>{{ menu.meta?.title }}</span>
        </template>
        <!-- 递归渲染子菜单 -->
        <dynamic-menu :menu-list="menu.children" />
      </el-sub-menu>

      <!-- 没有子菜单的菜单项 -->
      <el-menu-item v-else :index="menu.path">
        <el-icon v-if="menu.meta?.icon">
          <component :is="getIconComponent(menu.meta.icon)" />
        </el-icon>
        <template #title>
          {{ menu.meta?.title }}
        </template>
      </el-menu-item>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { usePermissionStore } from '@/stores/permission'

// 定义props
const props = defineProps({
  menuList: {
    type: Array,
    default: () => []
  }
})

// 获取权限store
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

// 如果没有传入菜单列表，则使用权限store中的路由
const menuList = computed(() => {
  return props.menuList && props.menuList.length > 0
    ? props.menuList
    : permissionStore.routes || []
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