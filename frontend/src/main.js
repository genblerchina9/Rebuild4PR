import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'

import App from './App.vue'
import router from './router'

// 样式导入顺序：主题变量 → Element Plus → 样式覆盖 → 全局样式 → 兼容性修复
import '@/assets/styles/theme.scss'  // 主题变量
import 'element-plus/dist/index.css'  // Element Plus 默认样式
import '@/assets/styles/element-plus-override.scss'  // Element Plus 样式覆盖
import '@/assets/styles/index.scss'  // 全局样式（含工具类）
import '@/styles/element-plus-fixes.css'  // 兼容性修复

// 权限控制
import './permission'

// 自定义指令
import directives from '@/directives'

// Lucide Icons 图标库（统一使用 Lucide Icons，不再使用 Element Plus Icons）
import * as LucideIcons from 'lucide-vue-next'

const app = createApp(App)

// 注册 Lucide Icons（全局注册常用图标，包含菜单所需的所有图标）
const commonLucideIcons = [
  // 基础图标
  'User', 'Users', 'Settings', 'Home', 'Menu', 'X', 'Search', 'Bell',
  'ChevronDown', 'ChevronRight', 'ChevronLeft', 'ChevronUp', 'ChevronsDown', 'ChevronsUp',
  'LogOut', 'LogIn',
  // 文件和文档
  'FileText', 'File', 'Files', 'Folder', 'FolderOpen', 'Download', 'Upload',
  'BookOpen', 'Code',
  // 操作图标
  'Check', 'CheckCircle', 'XCircle', 'Eye', 'EyeOff', 'Edit', 'Trash2', 'Trash',
  'Plus', 'PlusCircle', 'Minus', 'RefreshCw', 'RotateCcw', 'Save', 'Copy',
  // 导航和布局
  'LayoutDashboard', 'Grid', 'Grid3x3', 'List', 'MoreVertical', 'MoreHorizontal',
  'ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'ArrowUpDown',
  'Layers', 'Navigation',
  // 数据和图表
  'TrendingUp', 'TrendingDown', 'BarChart', 'BarChart3', 'PieChart', 'LineChart',
  // 通知和警告
  'AlertCircle', 'AlertTriangle', 'Info', 'HelpCircle', 'Shield', 'ShieldAlert',
  // 时间和日期
  'Calendar', 'Clock', 'Timer',
  // 其他
  'Key', 'Lock', 'Unlock', 'Map', 'Package', 'Phone', 'Zap',
  'Printer', 'QrCode', 'Scan', 'Share', 'Star', 'Tag', 'Ticket', 'Play', 'Video',
  'ZoomIn', 'ZoomOut', 'Monitor', 'Building', 'Building2', 'ShoppingBag',
  'DollarSign', 'CreditCard', 'Wallet', 'Megaphone', 'Trophy', 'Target', 'Compass', 'Car',
  'GitBranch', 'FileEdit', 'FileSearch', 'Filter', 'SlidersHorizontal',
  'Clipboard', 'ClipboardCheck', 'ClipboardCopy', 'Table'
]

for (const iconName of commonLucideIcons) {
  if (LucideIcons[iconName]) {
    app.component(iconName, LucideIcons[iconName])
  }
}

// 全局属性
app.config.globalProperties.$ELEMENT = {
  size: 'default',
  zIndex: 3000
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, {
  locale: zhCn,
})
app.use(directives)

// 等待路由初始导航完成（动态路由加载）后再挂载，避免 "No match found" 警告
router.isReady().then(() => {
  app.mount('#app')
})
