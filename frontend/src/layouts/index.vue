<template>
  <div class="app-wrapper" :class="{ 'is-collapsed': isCollapsed }">
    <!-- 侧边栏 -->
    <div class="sidebar-container">
      <div class="sidebar-logo">
        <div class="logo-left">
          <img src="/logo.svg" alt="Logo" class="logo-img" v-if="!isCollapsed">
          <img src="/logo.svg" alt="Logo" class="logo-img-collapsed" v-else>
          <span class="logo-title" v-if="!isCollapsed">小函</span>
        </div>
        <!-- 折叠按钮移至侧边栏区域 -->
        <div class="collapse-btn" @click="toggleCollapse" v-if="!isCollapsed">
          <el-icon><Fold /></el-icon>
        </div>
        <div class="collapse-btn" @click="toggleCollapse" v-else>
          <el-icon><Expand /></el-icon>
        </div>
      </div>

      <el-menu
        :default-active="activeMenu"
        class="sidebar-menu"
        :collapse="isCollapsed"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        router
      >
        <!-- 菜单加载状态 -->
        <div v-if="!shouldShowMenu" class="menu-loading">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>加载菜单中...</span>
        </div>
        <!-- 动态菜单组件 -->
        <DynamicMenu v-else />
      </el-menu>
    </div>

    <!-- 主内容区域 -->
    <div class="main-container">
      <!-- 顶部面包屑导航 -->
      <div class="breadcrumb-nav">
        <el-breadcrumb separator="/" class="breadcrumb">
          <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item v-for="(item, index) in breadcrumbList" :key="index">
            {{ item }}
          </el-breadcrumb-item>
        </el-breadcrumb>

        <div class="navbar-right">
          <!-- 组织信息显示 -->
          <div class="org-info" v-if="orgDisplayName">
            <el-icon class="org-icon"><OfficeBuilding /></el-icon>
            <span class="org-name">{{ orgDisplayName }}</span>
          </div>

          <el-dropdown trigger="click">
            <div class="avatar-container">
              <el-avatar :size="32" :src="userAvatar" />
              <span class="username">{{ username }}</span>
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="handleProfile">
                  <el-icon><User /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item @click="handleSettings">
                  <el-icon><Setting /></el-icon>
                  系统设置
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>

      <!-- 页面内容 -->
      <div class="app-main">
        <router-view v-slot="{ Component, route }">
          <transition name="fade-transform" mode="out-in">
            <component :is="Component" :key="route.path" />
          </transition>
        </router-view>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'
import DynamicMenu from '@/components/DynamicMenu/index.vue'
import { Loading } from '@element-plus/icons-vue'

// Store
const userStore = useUserStore()
const permissionStore = usePermissionStore()

// 响应式数据
const isCollapsed = ref(false)
const isLoading = ref(false) // 使用静态路由，无需加载

// 路由相关
const route = useRoute()
const router = useRouter()

// 计算属性
const username = computed(() => userStore.displayName || '管理员')
const userAvatar = computed(() => userStore.avatar || '')
const activeMenu = computed(() => route.path)
const orgDisplayName = computed(() => userStore.orgDisplayName)

// 菜单始终显示（使用静态路由）
const shouldShowMenu = computed(() => true)

const breadcrumbList = computed(() => {
  const matched = route.matched.filter(item => item.meta && item.meta.title)
  return matched.map(item => item.meta.title)
})

// 方法
const toggleCollapse = () => {
  isCollapsed.value = !isCollapsed.value
}

const handleProfile = () => {
  router.push('/profile')
}

const handleSettings = () => {
  router.push('/settings')
}

const handleLogout = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要退出登录吗？',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    )

    // 调用user store的logout方法
    await userStore.logout()

    // 清除权限信息
    permissionStore.resetPermission()

    // 跳转到登录页
    router.push('/login')
  } catch (error) {
    if (error !== 'cancel') {
      console.error('退出登录失败:', error)
    }
  }
}

</script>

<style lang="scss" scoped>
.app-wrapper {
  display: grid;
  grid-template-columns: $sidebar-width 1fr;
  height: 100vh;
  overflow: hidden;
  transition: grid-template-columns 0.3s ease;

  &.is-collapsed {
    grid-template-columns: $sidebar-collapsed-width 1fr;
  }
}

.sidebar-container {
  width: $sidebar-width;
  height: 100vh;
  background-color: #304156;
  overflow: hidden;
  position: relative;
  z-index: 1000;
  transition: width 0.3s ease;

  .app-wrapper.is-collapsed & {
    width: $sidebar-collapsed-width;
  }
}

.sidebar-logo {
  height: $header-height;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  background-color: #2b2f3a;
  transition: all 0.3s ease;
  overflow: hidden;
  position: relative;

  .logo-left {
    display: flex;
    align-items: center;
    flex: 1;
    min-width: 0;
  }

  .logo-img {
    width: 32px;
    height: 32px;
    margin-right: 12px;
    flex-shrink: 0;
    transition: margin 0.3s ease;
  }

  .logo-img-collapsed {
    width: 32px;
    height: 32px;
    margin: 0 auto;
    flex-shrink: 0;
  }

  .logo-title {
    color: #fff;
    font-size: 18px;
    font-weight: 600;
    white-space: nowrap;
    opacity: 1;
    transition: opacity 0.3s ease;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .collapse-btn {
    font-size: 18px;
    cursor: pointer;
    color: #bfcbd9;
    padding: 6px;
    border-radius: 4px;
    transition: all 0.3s ease;
    display: flex;
    align-items: center;
    justify-content: center;
    min-width: 30px;
    height: 30px;
    flex-shrink: 0;
    margin-left: 8px;

    &:hover {
      color: #409EFF;
      background-color: rgba(255, 255, 255, 0.1);
    }

    &:active {
      transform: scale(0.95);
    }
  }
}

.sidebar-menu {
  border-right: none;
  height: calc(100vh - #{$header-height});
  overflow-y: auto;

  &:not(.el-menu--collapse) {
    width: $sidebar-width;
  }
}

.main-container {
  display: flex;
  flex-direction: column;
  position: relative;
  min-width: 0;
  overflow: hidden;
}

.breadcrumb-nav {
  height: $header-height;
  min-height: $header-height;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  background-color: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  position: relative;
  z-index: 1001;
  overflow: hidden;
  flex-shrink: 0;

  .breadcrumb {
    font-size: 14px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    flex: 1;
    min-width: 0;
  }
}

.navbar-right {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 12px;

  .org-info {
    display: flex;
    align-items: center;
    padding: 6px 12px;
    background-color: #f0f9ff;
    border: 1px solid #bfdbfe;
    border-radius: 6px;
    transition: all 0.3s;

    .org-icon {
      font-size: 16px;
      color: #3b82f6;
      margin-right: 6px;
      flex-shrink: 0;
    }

    .org-name {
      font-size: 13px;
      font-weight: 500;
      color: #1d4ed8;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      max-width: 180px;
    }

    &:hover {
      background-color: #e0f2fe;
      border-color: #93c5fd;
    }
  }

  .avatar-container {
    display: flex;
    align-items: center;
    cursor: pointer;
    padding: 8px 12px;
    border-radius: 4px;
    transition: background-color 0.3s;
    min-width: 0;

    &:hover {
      background-color: #f5f7fa;
    }

    .username {
      margin: 0 8px;
      font-size: 14px;
      color: #606266;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      max-width: 120px;
    }
  }
}

.app-main {
  flex: 1;
  padding: 16px;
  background-color: #f0f2f5;
  overflow-y: auto;
}

// 过渡动画
.fade-transform-enter-active,
.fade-transform-leave-active {
  transition: all 0.3s ease;
}

.fade-transform-enter-from {
  opacity: 0;
  transform: translateX(-30px);
}

.fade-transform-leave-to {
  opacity: 0;
  transform: translateX(30px);
}

// 响应式设计
@media (max-width: 768px) {
  .app-wrapper {
    grid-template-columns: 1fr; /* 移动端只显示主内容 */

    &.is-collapsed {
      grid-template-columns: 1fr;
    }
  }

  .sidebar-container {
    position: fixed;
    top: 0;
    left: 0;
    width: $sidebar-width !important;
    z-index: 1020;
    transform: translateX(-100%);
    transition: transform 0.3s ease;

    &:not(.is-collapsed) {
      transform: translateX(0);
    }
  }

  .breadcrumb-nav {
    padding-left: 8px;
    padding-right: 8px;
  }

  .app-main {
    padding: 8px;
  }

  .sidebar-logo {
    .logo-title {
      display: none;
    }

    .collapse-btn {
      margin-left: 4px;
    }
  }

  .breadcrumb {
    display: none;
  }

  .navbar-right {
    gap: 8px;

    .org-info {
      padding: 4px 8px;

      .org-name {
        max-width: 100px;
        font-size: 12px;
      }

      .org-icon {
        font-size: 14px;
        margin-right: 4px;
      }
    }

    .username {
      display: none;
    }
  }
}

// 折叠菜单样式 - Element Plus 原生支持，只需简单调整
.sidebar-menu.el-menu--collapse {
  width: $sidebar-collapsed-width !important;
}

// 菜单加载状态样式
.menu-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px;
  color: #bfcbd9;

  .el-icon {
    font-size: 20px;
    margin-bottom: 8px;

    &.is-loading {
      animation: rotate 1s linear infinite;
    }
  }

  span {
    font-size: 14px;
    opacity: 0.8;
  }
}

@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

</style>