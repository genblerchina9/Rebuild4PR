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
        <router-view v-slot="{ Component }">
          <transition name="fade-transform" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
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
const isLoading = ref(true)

// 路由相关
const route = useRoute()
const router = useRouter()

// 计算属性
const username = computed(() => userStore.displayName || '管理员')
const userAvatar = computed(() => userStore.avatar || '')
const activeMenu = computed(() => route.path)
const orgDisplayName = computed(() => userStore.orgDisplayName)

// 计算菜单是否应该显示
const shouldShowMenu = computed(() => {
  const hasRoutes = permissionStore.routes && permissionStore.routes.length > 0
  if (hasRoutes) {
    isLoading.value = false // 直接在这里更新isLoading
  }
  return hasRoutes
})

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

// 监听路由变化，更新面包屑
watch(
  () => route.path,
  () => {
    // 这里可以添加路由变化的逻辑
  }
)

// 监听权限数据变化
watch(
  () => permissionStore.routes,
  (newRoutes) => {
    if (newRoutes && newRoutes.length > 0) {
      isLoading.value = false
    }
  },
  { immediate: true, deep: true }
)

// 监听权限数据加载过程
watch(
  () => permissionStore.addRoutes,
  (newRoutes) => {
    if (newRoutes && newRoutes.length > 0) {
      isLoading.value = false
    }
  },
  { immediate: true, deep: true }
)

// 监听折叠状态变化，动态控制菜单文字显示
watch(
  isCollapsed,
  (newValue) => {
    // 使用nextTick确保DOM更新后再操作
    nextTick(() => {
      handleMenuTextDisplay(newValue)
    })

    // 设置定时器，在Element Plus完成动画后再次处理
    setTimeout(() => {
      handleMenuTextDisplay(newValue)
    }, 350) // Element Plus折叠动画大约300ms

    // 设置更长时间的定时器，确保最终状态正确
    setTimeout(() => {
      handleMenuTextDisplay(newValue)
    }, 600)
  },
  { immediate: true }
)

// 动态控制菜单文字显示的函数
const handleMenuTextDisplay = (collapsed) => {
  if (collapsed) {
    // 折叠时：只隐藏第一个子菜单（系统管理）的文字，避免影响其他菜单
    const firstMenuTitle = document.querySelector('.el-sub-menu:first-child .el-sub-menu__title span')
    if (firstMenuTitle) {
      // 保存原始文字和完整样式以便精确恢复
      if (!firstMenuTitle.dataset.originalText) {
        firstMenuTitle.dataset.originalText = firstMenuTitle.textContent
        // 保存完整的计算样式
        const computedStyle = window.getComputedStyle(firstMenuTitle)
        firstMenuTitle.dataset.originalDisplay = computedStyle.display
        firstMenuTitle.dataset.originalVisibility = computedStyle.visibility
        firstMenuTitle.dataset.originalOpacity = computedStyle.opacity
        firstMenuTitle.dataset.originalPosition = computedStyle.position
        firstMenuTitle.dataset.originalWidth = computedStyle.width
        firstMenuTitle.dataset.originalHeight = computedStyle.height
        firstMenuTitle.dataset.originalMargin = computedStyle.margin
        firstMenuTitle.dataset.originalPadding = computedStyle.padding
        firstMenuTitle.dataset.originalFontSize = computedStyle.fontSize
        firstMenuTitle.dataset.originalLineHeight = computedStyle.lineHeight
        firstMenuTitle.dataset.originalTransform = computedStyle.transform
      }

      // 使用更强力的隐藏方法
      firstMenuTitle.style.cssText = `
        display: none !important;
        visibility: hidden !important;
        opacity: 0 !important;
        width: 0 !important;
        height: 0 !important;
        overflow: hidden !important;
        position: absolute !important;
        left: -9999px !important;
        top: -9999px !important;
        font-size: 0 !important;
        line-height: 0 !important;
        text-indent: -9999px !important;
        letter-spacing: -100px !important;
        word-spacing: -100px !important;
        margin: 0 !important;
        padding: 0 !important;
        border: none !important;
        transform: scale(0) !important;
        clip: rect(0, 0, 0, 0) !important;
        clip-path: inset(50%) !important;
        -webkit-clip-path: inset(50%) !important;
        pointer-events: none !important;
        user-select: none !important;
      `
      // 清空文字内容
      firstMenuTitle.textContent = ''

      // 添加自定义属性标记
      firstMenuTitle.setAttribute('data-force-hidden', 'true')
    }
  } else {
    // 展开时：精确恢复第一个子菜单的样式和文字
    const firstMenuTitle = document.querySelector('.el-sub-menu:first-child .el-sub-menu__title span')
    if (firstMenuTitle && firstMenuTitle.dataset.originalText) {
      // 移除强制隐藏标记
      firstMenuTitle.removeAttribute('data-force-hidden')

      // 清除所有强制样式，让Element Plus自然恢复
      const propertiesToRemove = [
        'display', 'visibility', 'opacity', 'width', 'height', 'overflow',
        'position', 'left', 'top', 'font-size', 'line-height', 'text-indent',
        'letter-spacing', 'word-spacing', 'margin', 'padding', 'border',
        'transform', 'clip', 'clip-path', '-webkit-clip-path',
        'pointer-events', 'user-select'
      ]

      propertiesToRemove.forEach(prop => {
        firstMenuTitle.style.removeProperty(prop)
      })

      // 恢复原始文字
      firstMenuTitle.textContent = firstMenuTitle.dataset.originalText

      // 确保Element Plus能正确重新计算样式
      // 强制重新计算布局
      const parent = firstMenuTitle.parentElement
      if (parent) {
        const originalDisplay = parent.style.display
        parent.style.display = 'none'
        // 强制重排
        parent.offsetHeight // 触发重排
        parent.style.display = originalDisplay || ''
      }
    }
  }
}

// 使用MutationObserver监听DOM变化
let observer = null

const startObserver = () => {
  if (observer) {
    observer.disconnect()
  }

  observer = new MutationObserver((mutations) => {
    mutations.forEach((mutation) => {
      if (mutation.type === 'childList' || mutation.type === 'characterData') {
        // 如果当前是折叠状态，重新应用隐藏逻辑
        if (isCollapsed.value) {
          setTimeout(() => {
            handleMenuTextDisplay(true)
          }, 50) // 短暂延迟确保DOM更新完成
        }
      }
    })
  })

  // 观察菜单容器的变化
  const menuContainer = document.querySelector('.sidebar-menu')
  if (menuContainer) {
    observer.observe(menuContainer, {
      childList: true,
      subtree: true,
      characterData: true,
      attributes: true
    })
  }
}

const stopObserver = () => {
  if (observer) {
    observer.disconnect()
    observer = null
  }
}

// 组件挂载时初始化
onMounted(() => {
  // 如果已经有路由数据，停止加载状态
  if (permissionStore.routes && permissionStore.routes.length > 0) {
    isLoading.value = false
  } else {
    // 给一个短暂的延迟，以防权限数据正在加载
    setTimeout(() => {
      if (permissionStore.routes && permissionStore.routes.length > 0) {
        isLoading.value = false
      } else {
        // 强制重新获取权限数据
        setTimeout(async () => {
          try {
            const userStore = useUserStore()
            if (userStore.permissions && userStore.permissions.length > 0) {
              await permissionStore.generateRoutes(userStore.permissions)
            }
          } catch (error) {
            console.error('Layout onMounted - forced route generation failed:', error)
          }
        }, 500)
      }
    }, 1000)
  }

  // 初始化菜单文字显示状态
  nextTick(() => {
    handleMenuTextDisplay(isCollapsed.value)
    // 启动MutationObserver监听DOM变化
    startObserver()
  })
})

// 组件卸载时清理
onUnmounted(() => {
  stopObserver()
})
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

// 确保菜单项在折叠状态下的正确显示
.el-menu--collapse {
  .el-sub-menu {
    .el-sub-menu__title {
      span {
        height: 0 !important;
        width: 0 !important;
        overflow: hidden !important;
        visibility: hidden !important;
        display: inline-block !important;
        font-size: 0 !important;
        line-height: 0 !important;
        margin: 0 !important;
        padding: 0 !important;
      }
    }
  }

  .el-menu-item {
    span {
      height: 0 !important;
      width: 0 !important;
      overflow: hidden !important;
      visibility: hidden !important;
      display: inline-block !important;
      font-size: 0 !important;
      line-height: 0 !important;
      margin: 0 !important;
      padding: 0 !important;
    }
  }
}

// 特殊处理第一个菜单项的文字隐藏问题
.el-menu--collapse {
  .el-sub-menu:first-child,
  .el-menu-item:first-child {
    .el-sub-menu__title span,
    & span {
      height: 0 !important;
      width: 0 !important;
      overflow: hidden !important;
      visibility: hidden !important;
      display: none !important;
      font-size: 0 !important;
      line-height: 0 !important;
      margin: 0 !important;
      padding: 0 !important;
      position: absolute !important;
      left: -9999px !important;
      top: -9999px !important;
    }
  }
}

// 全面的菜单文字隐藏控制
.el-menu--collapse {
  // 强制隐藏所有菜单文字
  .el-sub-menu__title span,
  .el-menu-item span {
    min-width: 0 !important;
    max-width: 0 !important;
    white-space: nowrap !important;
    text-overflow: clip !important;
    word-break: keep-all !important;
    letter-spacing: -100px !important;
    text-indent: -9999px !important;
  }

  // 针对Element Plus子菜单的特殊处理 - 更强力的规则
  .el-sub-menu {
    .el-sub-menu__title {
      span {
        display: none !important;
        width: 0 !important;
        height: 0 !important;
        padding: 0 !important;
        margin: 0 !important;
        overflow: hidden !important;
        visibility: hidden !important;
        font-size: 0 !important;
        line-height: 0 !important;
        position: absolute !important;
        left: -9999px !important;
        top: -9999px !important;
      }
    }
  }

  // 针对第一个子菜单（系统管理）的特别强化处理
  .el-sub-menu:nth-child(1) {
    .el-sub-menu__title {
      span {
        display: none !important;
        width: 0 !important;
        height: 0 !important;
        max-width: 0 !important;
        min-width: 0 !important;
        padding: 0 !important;
        margin: 0 !important;
        overflow: hidden !important;
        visibility: hidden !important;
        font-size: 0 !important;
        line-height: 0 !important;
        position: absolute !important;
        left: -9999px !important;
        top: -9999px !important;
        opacity: 0 !important;
        transform: scale(0) !important;
        clip: rect(0, 0, 0, 0) !important;
        clip-path: inset(50%) !important;
      }
    }
  }

  // 确保所有子菜单和菜单项的标题文字都被隐藏
  .el-sub-menu,
  .el-menu-item {
    .el-sub-menu__title,
    & {
      span {
        opacity: 0 !important;
        transform: scale(0) !important;
        transition: all 0.3s ease !important;
      }
    }
  }
}

// 系统性解决菜单文字显示问题 - 使用Element Plus的折叠状态类
.el-menu--collapse {
  // 解决方案：使用更精确的Element Plus选择器
  .el-sub-menu {
    .el-sub-menu__title {
      span {
        // 完全隐藏文字的复合方案
        display: none !important;
        visibility: hidden !important;
        opacity: 0 !important;
        width: 0 !important;
        height: 0 !important;
        font-size: 0 !important;
        line-height: 0 !important;
        overflow: hidden !important;
        text-indent: -9999px !important;
        letter-spacing: -100px !important;
        word-spacing: -100px !important;
        padding: 0 !important;
        margin: 0 !important;
        border: none !important;
        outline: none !important;
        box-shadow: none !important;
        background: transparent !important;
        color: transparent !important;
        transform: scale(0) !important;
        position: absolute !important;
        left: -10000px !important;
        top: -10000px !important;
        z-index: -9999 !important;
        clip: rect(0, 0, 0, 0) !important;
        clip-path: inset(50%) !important;
        -webkit-clip-path: inset(50%) !important;
        pointer-events: none !important;
        user-select: none !important;
        -webkit-user-select: none !important;
        -moz-user-select: none !important;
        -ms-user-select: none !important;
      }
    }
  }

  // 特别针对第一个子菜单的额外保护
  .el-sub-menu:first-child {
    .el-sub-menu__title {
      span {
        // 双重保险 - 确保第一个菜单文字完全隐藏
        max-width: 0 !important;
        min-width: 0 !important;
        white-space: nowrap !important;
        text-overflow: clip !important;
        text-transform: uppercase !important;
        text-decoration: none !important;
        text-align: left !important;
        vertical-align: baseline !important;
        float: none !important;
        clear: none !important;
        cursor: default !important;
      }
    }
  }

  // 针对所有菜单项的通用规则
  .el-menu-item {
    span {
      // 确保普通菜单项的文字也正确隐藏
      display: none !important;
      visibility: hidden !important;
      opacity: 0 !important;
      width: 0 !important;
      height: 0 !important;
      font-size: 0 !important;
      line-height: 0 !important;
      overflow: hidden !important;
      text-indent: -9999px !important;
      position: absolute !important;
      left: -9999px !important;
      top: -9999px !important;
    }
  }
}

// 确保展开时菜单文字正确显示（非折叠状态）
.sidebar-container:not(.is-collapsed) {
  .el-menu:not(.el-menu--collapse) {
    .el-sub-menu__title span,
    .el-menu-item span {
      opacity: 1 !important;
      transform: scale(1) !important;
      height: auto !important;
      width: auto !important;
      visibility: visible !important;
      display: inline !important;
      font-size: inherit !important;
      line-height: inherit !important;
      margin: inherit !important;
      padding: inherit !important;
      position: static !important;
      left: auto !important;
      top: auto !important;
      min-width: auto !important;
      max-width: none !important;
      letter-spacing: normal !important;
      text-indent: 0 !important;
      white-space: nowrap !important;
      text-overflow: ellipsis !important;
      filter: none !important;
      clip: auto !important;
      clip-path: none !important;
      z-index: auto !important;
    }
  }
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