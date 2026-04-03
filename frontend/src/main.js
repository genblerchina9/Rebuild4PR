import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'

import App from './App.vue'
import router from './router'
import i18n from '@/locales'

// 样式导入顺序：浅色变量 → Element Plus 默认 → EP暗色 → 我方暗色覆盖 → 组件覆盖 → 全局 → 修复
import '@/assets/styles/theme.scss'  // 1. 主题变量（浅色 :root）
import 'element-plus/dist/index.css'  // 2. Element Plus 默认样式
import 'element-plus/theme-chalk/dark/css-vars.css'  // 3. EP 暗色变量（html.dark）
import '@/assets/styles/theme-dark.scss'  // 4. 我方暗色覆盖（html.dark，覆盖EP暗色默认值）
import '@/assets/styles/element-plus-override.scss'  // 5. Element Plus 组件样式覆盖
import '@/assets/styles/index.scss'  // 6. 全局样式（含工具类）
import '@/styles/element-plus-fixes.css'  // 7. 兼容性修复
import '@/assets/styles/vxe-table-theme.scss'  // 8. VxeTable 主题适配

// VxeTable 高级表格
import { setupVxeTable } from '@/plugins/vxe-table'

// vue-print-next 打印
import { vPrint } from 'vue-print-next'

// 权限控制：路由守卫已在 router/index.js 中统一注册，无需重复导入 permission.js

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
  'Paperclip', 'FileSpreadsheet',
  'BookOpen', 'Code',
  // 操作图标
  'Check', 'CheckCircle', 'XCircle', 'Eye', 'EyeOff', 'Edit', 'Trash2', 'Trash',
  'Plus', 'PlusCircle', 'Minus', 'RefreshCw', 'RotateCcw', 'Save', 'Copy',
  // 导航和布局
  'LayoutDashboard', 'Grid', 'Grid3x3', 'List', 'MoreVertical', 'MoreHorizontal',
  'ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'ArrowUpDown', 'ArrowRightLeft',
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
  'Clipboard', 'ClipboardCheck', 'ClipboardCopy', 'Table',
  'Maximize', 'Minimize',
  // 工作台扩展图标
  'Store', 'FilePlus', 'Hammer', 'ClipboardList', 'BarChart2',
  'FileCheck', 'ScrollText', 'Receipt',
  // 菜单图标扩展
  'Handshake', 'Activity', 'MessageSquare', 'MapPin',
  // 主题切换图标
  'Sun', 'Moon',
  // 水电煤仪表图标
  'Gauge', 'Banknote', 'CheckCheck',
  // 商户账号管理
  'UserCog',
  // 联营结算
  'Calculator',
  // 编码规则
  'Hash'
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

var pinia = createPinia()
app.use(pinia)
app.use(router)
app.use(i18n)
app.use(ElementPlus)

// 初始化设置（从 localStorage 恢复主题等偏好，必须在 pinia 注册后执行）
import { useSettingsStore } from '@/stores/settings'
useSettingsStore().init()
app.use(directives)

// 注册 VxeTable（高级表格组件）
setupVxeTable(app)

// 注册打印指令 v-print
app.directive('print', vPrint)

// 等待路由初始导航完成（动态路由加载）后再挂载，避免 "No match found" 警告
router.isReady().then(() => {
  app.mount('#app')
})
