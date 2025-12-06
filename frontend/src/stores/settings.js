import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useSettingsStore = defineStore('settings', () => {
  // 状态
  const theme = ref('light')
  const sidebarCollapsed = ref(false)
  const showTagsView = ref(true)
  const showBreadcrumb = ref(true)
  const showHamburger = ref(true)
  const showScreenfull = ref(true)
  const showThemeSwitch = ref(true)
  const showLangSwitch = ref(false)
  const showNotice = ref(true)
  const tagsView = ref([])
  const cachedViews = ref([])

  // 默认主题配置
  const defaultTheme = {
    theme: 'light',
    themeColor: '#409EFF',
    themeStyle: 'default'
  }

  // 主题配置
  const themeConfig = ref({ ...defaultTheme })

  // 方法
  const setTheme = (newTheme) => {
    theme.value = newTheme
    themeConfig.value.theme = newTheme
    saveSettings()
  }

  const setThemeColor = (color) => {
    themeConfig.value.themeColor = color
    saveSettings()
  }

  const setSidebarCollapsed = (collapsed) => {
    sidebarCollapsed.value = collapsed
    saveSettings()
  }

  const toggleSidebar = () => {
    sidebarCollapsed.value = !sidebarCollapsed.value
    saveSettings()
  }

  const setShowTagsView = (show) => {
    showTagsView.value = show
    saveSettings()
  }

  const setShowBreadcrumb = (show) => {
    showBreadcrumb.value = show
    saveSettings()
  }

  const setShowHamburger = (show) => {
    showHamburger.value = show
    saveSettings()
  }

  const setShowScreenfull = (show) => {
    showScreenfull.value = show
    saveSettings()
  }

  const setShowThemeSwitch = (show) => {
    showThemeSwitch.value = show
    saveSettings()
  }

  const setShowLangSwitch = (show) => {
    showLangSwitch.value = show
    saveSettings()
  }

  const setShowNotice = (show) => {
    showNotice.value = show
    saveSettings()
  }

  // 标签页相关
  const addTagView = (view) => {
    if (view.name) {
      if (tagsView.value.some(v => v.path === view.path)) return
      tagsView.value.push({
        name: view.name,
        path: view.path,
        title: view.meta?.title || view.name,
        meta: { ...view.meta }
      })
      addCachedView(view)
    }
  }

  const removeTagView = (view) => {
    const index = tagsView.value.findIndex(v => v.path === view.path)
    if (index > -1) {
      tagsView.value.splice(index, 1)
    }
    removeCachedView(view)
  }

  const closeOtherTags = (view) => {
    if (view.name) {
      tagsView.value = tagsView.value.filter(v => v.path === view.path)
      cachedViews.value = cachedViews.value.filter(name => name === view.name)
    }
  }

  const closeAllTags = () => {
    tagsView.value = []
    cachedViews.value = []
  }

  const addCachedView = (view) => {
    if (view.name && !cachedViews.value.includes(view.name)) {
      if (view.meta?.keepAlive) {
        cachedViews.value.push(view.name)
      }
    }
  }

  const removeCachedView = (view) => {
    const index = cachedViews.value.indexOf(view.name)
    if (index > -1) {
      cachedViews.value.splice(index, 1)
    }
  }

  // 保存设置到本地存储
  const saveSettings = () => {
    localStorage.setItem('settings', JSON.stringify({
      theme: theme.value,
      sidebarCollapsed: sidebarCollapsed.value,
      showTagsView: showTagsView.value,
      showBreadcrumb: showBreadcrumb.value,
      showHamburger: showHamburger.value,
      showScreenfull: showScreenfull.value,
      showThemeSwitch: showThemeSwitch.value,
      showLangSwitch: showLangSwitch.value,
      showNotice: showNotice.value,
      themeConfig: themeConfig.value
    }))
  }

  // 从本地存储加载设置
  const loadSettings = () => {
    try {
      const savedSettings = localStorage.getItem('settings')
      if (savedSettings) {
        const settings = JSON.parse(savedSettings)
        theme.value = settings.theme || 'light'
        sidebarCollapsed.value = settings.sidebarCollapsed || false
        showTagsView.value = settings.showTagsView !== false
        showBreadcrumb.value = settings.showBreadcrumb !== false
        showHamburger.value = settings.showHamburger !== false
        showScreenfull.value = settings.showScreenfull !== false
        showThemeSwitch.value = settings.showThemeSwitch !== false
        showLangSwitch.value = settings.showLangSwitch || false
        showNotice.value = settings.showNotice !== false
        themeConfig.value = { ...defaultTheme, ...settings.themeConfig }
      }
    } catch (error) {
      console.error('加载设置失败:', error)
    }
  }

  // 重置设置
  const resetSettings = () => {
    theme.value = 'light'
    sidebarCollapsed.value = false
    showTagsView.value = true
    showBreadcrumb.value = true
    showHamburger.value = true
    showScreenfull.value = true
    showThemeSwitch.value = true
    showLangSwitch.value = false
    showNotice.value = true
    themeConfig.value = { ...defaultTheme }
    tagsView.value = []
    cachedViews.value = []
    localStorage.removeItem('settings')
  }

  // 应用主题到DOM
  const applyTheme = () => {
    const root = document.documentElement
    if (theme.value === 'dark') {
      root.classList.add('dark')
    } else {
      root.classList.remove('dark')
    }

    // 应用主题色
    root.style.setProperty('--el-color-primary', themeConfig.value.themeColor)
  }

  // 初始化
  const init = () => {
    loadSettings()
    applyTheme()
  }

  return {
    // 状态
    theme,
    sidebarCollapsed,
    showTagsView,
    showBreadcrumb,
    showHamburger,
    showScreenfull,
    showThemeSwitch,
    showLangSwitch,
    showNotice,
    tagsView,
    cachedViews,
    themeConfig,

    // 方法
    setTheme,
    setThemeColor,
    setSidebarCollapsed,
    toggleSidebar,
    setShowTagsView,
    setShowBreadcrumb,
    setShowHamburger,
    setShowScreenfull,
    setShowThemeSwitch,
    setShowLangSwitch,
    setShowNotice,
    addTagView,
    removeTagView,
    closeOtherTags,
    closeAllTags,
    saveSettings,
    loadSettings,
    resetSettings,
    applyTheme,
    init
  }
})