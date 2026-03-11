<template>
  <view class="home-page">
    <!-- ========== Brand Header ========== -->
    <view class="brand-header" :style="{ paddingTop: statusBarPx + 'px' }">
      <!-- decorative circles -->
      <view class="decor-circle decor-circle--1"></view>
      <view class="decor-circle decor-circle--2"></view>
      <view class="decor-circle decor-circle--3"></view>

      <!-- 商户身份显示商户信息卡片 -->
      <view v-if="userStore.isMerchant" class="merchant-card">
        <view class="merchant-info">
          <view class="merchant-avatar">&#x1F3ED;</view>
          <view class="merchant-detail">
            <view class="merchant-name-wrap">
              <text class="merchant-name">{{ userStore.merchantName }}</text>
              <text class="merchant-tag">商户</text>
            </view>
            <text class="merchant-meta">{{ userStore.shopInfo }}</text>
          </view>
        </view>
        <!-- 切换商户按钮（多个商户时显示） -->
        <view v-if="userStore.merchantCount > 1" class="merchant-switch" @click="showMerchantPicker">
          <text>切换商户 ({{ userStore.merchantCount }})</text>
          <text class="merchant-switch-arrow">&#x203A;</text>
        </view>
      </view>

      <!-- 商管身份显示原有头部信息 -->
      <view v-else>
        <!-- greeting row -->
        <view class="header-greeting">
          <view class="greeting-left">
            <text class="greeting-text">{{ greeting }}，{{ displayName }}</text>
            <text class="greeting-date">{{ currentDate }}</text>
          </view>
          <view class="greeting-right" @click="goToMessages">
            <view class="bell-wrap">
              <text class="bell-icon">&#x1F514;</text>
              <view v-if="appStore.unreadCount > 0" class="bell-badge">
                <text class="bell-badge-text">{{ appStore.unreadCount > 99 ? '99+' : appStore.unreadCount }}</text>
              </view>
            </view>
          </view>
        </view>

        <!-- role selector -->
        <scroll-view scroll-x class="role-scroll" :show-scrollbar="false">
          <view class="role-list">
            <view
              v-for="role in roles"
              :key="role.key"
              :class="['role-capsule', { 'role-capsule--active': activeRole === role.key }]"
              @click="switchRole(role.key)"
            >
              <text class="role-capsule__icon">{{ role.icon }}</text>
              <text class="role-capsule__label">{{ role.label }}</text>
            </view>
          </view>
        </scroll-view>
      </view>

      <!-- KPI cards 2x2 grid -->
      <view class="kpi-grid" :class="{ 'kpi-grid--merchant': userStore.isMerchant }">
        <KpiCard
          v-for="(kpi, idx) in currentKpiList"
          :key="idx"
          :value="kpi.value"
          :label="kpi.label"
          :trend="kpi.trend"
        />
      </view>

      <!-- 商户合同信息卡片 -->
      <view v-if="userStore.isMerchant" class="merchant-contract-card">
        <view class="contract-header">
          <text class="contract-title">当前合同</text>
          <text class="contract-status">生效中</text>
        </view>
        <view class="contract-row">
          <text class="contract-label">合同编号</text>
          <text class="contract-value">{{ userStore.contractNo || '-' }}</text>
        </view>
        <view class="contract-row">
          <text class="contract-label">铺位</text>
          <text class="contract-value">{{ userStore.shopInfo || '-' }}</text>
        </view>
        <view class="contract-row">
          <text class="contract-label">面积</text>
          <text class="contract-value">{{ currentContractArea || '-' }}</text>
        </view>
      </view>

      <!-- wave transition -->
      <view class="wave-transition"></view>
    </view>

    <!-- ========== Content Area ========== -->
    <scroll-view
      scroll-y
      class="content-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="onScrollToLower"
    >
      <!-- quick actions card -->
      <view class="section-card quick-actions">
        <view class="quick-grid">
          <view
            v-for="action in quickActions"
            :key="action.label"
            class="quick-item"
            @click="navigateTo(action.url)"
          >
            <AppIcon :name="action.iconName" :bg-color="action.bg" size="medium" />
            <text class="quick-label">{{ action.label }}</text>
          </view>
        </view>
      </view>

      <!-- todo card（商户身份隐藏） -->
      <view v-if="!userStore.isMerchant" class="section-card todo-section">
        <view class="section-header">
          <view class="section-title-wrap">
            <AppIcon name="workorder" size="small" bg-color="rgba(43,90,237,0.1)" />
            <text class="section-title">待办事项</text>
          </view>
          <text class="section-link" @click="navigateTo('/pagesApproval/approval/list')">查看全部 ></text>
        </view>

        <!-- todo tabs -->
        <view class="todo-tabs">
          <view
            v-for="tab in todoTabs"
            :key="tab.key"
            :class="['todo-tab', { 'todo-tab--active': todoTab === tab.key }]"
            @click="switchTodoTab(tab.key)"
          >
            <text class="todo-tab__text">{{ tab.label }}</text>
            <view v-if="tab.count > 0" class="todo-tab__badge">
              <text class="todo-tab__badge-text">{{ tab.count }}</text>
            </view>
          </view>
        </view>

        <!-- todo list -->
        <view class="todo-list">
          <TodoCard
            v-for="(item, idx) in filteredTodos"
            :key="idx"
            :title="item.title"
            :desc="item.desc"
            :badge="item.badge"
            :badge-type="item.badgeType"
            :color="item.color"
            @click="handleTodoClick(item)"
          />
          <view v-if="filteredTodos.length === 0" class="todo-empty">
            <text class="todo-empty__text">暂无待办事项</text>
          </view>
        </view>
      </view>
      <!-- 商户身份时显示商户专属内容 -->
      <view v-else class="section-card">
        <view class="section-header">
          <view class="section-title-wrap">
            <AppIcon name="sales" size="small" bg-color="rgba(43,90,237,0.1)" />
            <text class="section-title">销售趋势</text>
          </view>
        </view>
        <view style="padding: 20px; text-align: center; color: #999; font-size: 13px;">
          暂无销售数据
        </view>
      </view>

      <!-- store overview card（商户身份隐藏） -->
      <view v-if="!userStore.isMerchant" class="section-card store-section">
        <view class="section-header">
          <view class="section-title-wrap">
            <AppIcon name="contract" size="small" bg-color="rgba(43,90,237,0.1)" />
            <text class="section-title">门店概况</text>
          </view>
        </view>

        <view class="store-grid">
          <!-- occupancy ring -->
          <view class="store-item">
            <view class="ring-wrap">
              <view class="ring-bg">
                <view class="ring-fill" :style="ringStyle"></view>
              </view>
              <text class="ring-text">{{ storeData.occupancy }}{{ userStore.isMerchant ? '' : '%' }}</text>
            </view>
            <text class="store-label">{{ storeLabels.occupancy }}</text>
          </view>
          <!-- open count -->
          <view class="store-item">
            <text class="store-value store-value--success">{{ storeData.openCount }}</text>
            <text class="store-label">{{ storeLabels.openCount }}</text>
          </view>
          <!-- renovating count -->
          <view class="store-item">
            <text class="store-value store-value--warning">{{ storeData.renovatingCount }}</text>
            <text class="store-label">{{ storeLabels.renovatingCount }}</text>
          </view>
          <!-- vacant count -->
          <view class="store-item">
            <text class="store-value store-value--info">{{ storeData.vacantCount }}</text>
            <text class="store-label">{{ storeLabels.vacantCount }}</text>
          </view>
        </view>
      </view>

      <!-- bottom spacing for tabbar -->
      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { onShow, onHide } from '@dcloudio/uni-app'
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { getOverview, getTodos } from '@/api/dashboard'
import { setCache, getCache, getCacheForce, isOnline, removeCache } from '@/utils/cache'
import KpiCard from '@/components/KpiCard.vue'
import TodoCard from '@/components/TodoCard.vue'
import AppIcon from '@/components/AppIcon/index.vue'

const userStore = useUserStore()
const appStore = useAppStore()

// 当前合同面积
const currentContractArea = computed(function() {
  const contract = userStore.currentContract
  if (contract && contract.area) {
    return contract.area + '㎡'
  }
  return ''
})

// ---- state ----
const activeRole = ref('property')
const overview = ref({})
const todoList = ref([])
const todoTab = ref('all')
const statusBarPx = ref(0)
const scrollHeight = ref(0)

// ---- roles config (权限控制) ----
const allRoles = [
  { key: 'property', icon: '\uD83D\uDD27', label: '物业', perm: 'mobile:workbench:property' },
  { key: 'operation', icon: '\uD83C\uDFD7', label: '营运', perm: 'mobile:workbench:operation' },
  { key: 'finance', icon: '\uD83D\uDCB0', label: '财务', perm: 'mobile:workbench:finance' },
  { key: 'leasing', icon: '\uD83D\uDCCB', label: '招商', perm: 'mobile:workbench:leasing' },
  { key: 'merchant', icon: '\uD83C\uDFEA', label: '商户', perm: '__merchant__' }
]

// 根据用户权限过滤可见的工作台页签（admin角色看全部，商户仅看商户页签）
const roles = computed(() => {
  if (userStore.isMerchant) {
    return allRoles.filter(function(r) { return r.key === 'merchant' })
  }
  var isAdmin = userStore.roles.indexOf('admin') >= 0
  if (isAdmin) return allRoles.filter(function(r) { return r.key !== 'merchant' })
  return allRoles.filter(function(r) {
    return r.key !== 'merchant' && userStore.hasPermission(r.perm)
  })
})

// ---- KPI data by role (static fallback) ----
const roleKpiMap = {
  property: [
    { value: '12', label: '待处理工单', trend: '较昨日 +3' },
    { value: '3', label: '紧急工单', trend: '需优先处理' },
    { value: '8', label: '今日新建', trend: '较昨日 +2' },
    { value: '2', label: '超时工单', trend: '已超48小时' }
  ],
  operation: [
    { value: '5', label: '在建装修', trend: '' },
    { value: '3', label: '待验收', trend: '本周到期 1' },
    { value: '2', label: '待开业', trend: '' },
    { value: '4', label: '本月开业', trend: '完成率 80%' }
  ],
  finance: [
    { value: '86万', label: '待收金额', trend: '环比 +5%' },
    { value: '12万', label: '逾期金额', trend: '需跟进' },
    { value: '54万', label: '本月已收', trend: '完成率 63%' },
    { value: '7', label: '逾期笔数', trend: '较上月 -2' }
  ],
  leasing: [
    { value: '18', label: '活跃意向', trend: '本周新增 5' },
    { value: '6', label: '待确认', trend: '需跟进' },
    { value: '4', label: '本月签约', trend: '完成率 67%' },
    { value: '3', label: '到期合同', trend: '30天内到期' }
  ],
  merchant: [
    { value: '-', label: '今日销售', trend: '待填报' },
    { value: '-', label: '本月累计', trend: '' },
    { value: '-', label: '退场进度', trend: '' },
    { value: '-', label: '待处理', trend: '' }
  ]
}

// 商户 KPI 数据（从 overview API 获取）
const merchantKpiList = computed(function() {
  const d = overview.value || {}
  return [
    { value: d.salesToday || '-', label: '今日销售(元)', trend: '' },
    { value: d.salesMonth || '-', label: '本月累计', trend: '' },
    { value: d.renovationProgress || '-', label: '装修进度', trend: '' },
    { value: d.pendingTask || '-', label: '待处理', trend: '' }
  ]
})

// 物业角色 KPI：从 API overview.kpi 获取真实数据
const propertyKpiList = computed(function() {
  var kpi = (overview.value && overview.value.kpi) || {}
  return [
    { value: kpi.pendingWorkOrders != null ? String(kpi.pendingWorkOrders) : '-', label: '待处理工单', trend: '' },
    { value: kpi.urgentWorkOrders != null ? String(kpi.urgentWorkOrders) : '-', label: '紧急工单', trend: '需优先处理' },
    { value: kpi.todayWorkOrders != null ? String(kpi.todayWorkOrders) : '-', label: '今日新建', trend: '' },
    { value: kpi.overdueWorkOrders != null ? String(kpi.overdueWorkOrders) : '-', label: '超时工单', trend: '' }
  ]
})

const currentKpiList = computed(function() {
  // 商户身份使用动态数据
  if (userStore.isMerchant) {
    return merchantKpiList.value
  }
  // 物业角色使用 API 真实数据
  if (activeRole.value === 'property') {
    return propertyKpiList.value
  }
  // 其他商管角色暂用静态数据
  return roleKpiMap[activeRole.value] || roleKpiMap.property
})

// ---- quick actions (2 rows x 4) ----
const staffQuickActions = [
  { iconName: 'add', label: '创建工单', bg: 'rgba(43,90,237,0.1)', url: '/pagesWorkorder/workorder/create', perm: 'mobile:workbench:property' },
  { iconName: 'approval', label: '审批任务', bg: 'rgba(255,184,0,0.1)', url: '/pagesApproval/approval/list' },
  { iconName: 'intention', label: '招商意向', bg: 'rgba(102,126,234,0.1)', url: '/pagesBusiness/intention/list', perm: 'mobile:workbench:leasing' },
  { iconName: 'contract', label: '合同管理', bg: 'rgba(0,196,140,0.1)', url: '/pagesBusiness/contract/list', perm: 'mobile:workbench:leasing' },
  { iconName: 'renovation', label: '开业筹备', bg: 'rgba(255,152,0,0.1)', url: '/pagesBusiness/renovation/list', perm: 'mobile:workbench:operation' },
  { iconName: 'finance', label: '收付管理', bg: 'rgba(255,71,87,0.1)', url: '/pagesBusiness/finance/overview', perm: 'mobile:workbench:finance' },
  { iconName: 'pool', label: '工单池', bg: 'rgba(0,230,160,0.1)', url: '/pages/workorder/list', perm: 'mobile:workbench:property' },
  { iconName: 'message', label: '消息中心', bg: 'rgba(156,136,255,0.1)', url: '/pages/message/index' }
]

const merchantQuickActions = [
  { iconName: 'sales', label: '销售填报', bg: '#FFF3E0', url: '/pagesOperation/sales/index' },
  { iconName: 'renovation', label: '装修进度', bg: '#E8F5E9', url: '/pagesBusiness/renovation/list' },
  { iconName: 'termination', label: '退场进度', bg: '#E3F2FD', url: '/pagesOperation/termination/list' },
  { iconName: 'payment', label: '缴费查询', bg: '#FCE4EC', url: '/pagesBusiness/finance/overview' }
]

const quickActions = computed(function() {
  if (userStore.isMerchant) return merchantQuickActions
  return staffQuickActions.filter(function(action) {
    if (!action.perm) return true
    return userStore.hasPermission(action.perm)
  })
})

// ---- greeting ----
const displayName = computed(() => userStore.realname || userStore.username || '用户')

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 12) return '上午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const currentDate = computed(() => {
  const d = new Date()
  const weekDays = ['日', '一', '二', '三', '四', '五', '六']
  return d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日 周' + weekDays[d.getDay()]
})

// ---- todo tabs ----
const todoTabs = computed(() => {
  const all = todoList.value.length
  const overdue = todoList.value.filter(t => t.type === 'overdue').length
  const approval = todoList.value.filter(t => t.type === 'approval').length
  const task = todoList.value.filter(t => t.type === 'task').length
  return [
    { key: 'all', label: '全部', count: all },
    { key: 'overdue', label: '逾期', count: overdue },
    { key: 'approval', label: '审批', count: approval },
    { key: 'task', label: '任务', count: task }
  ]
})

const filteredTodos = computed(() => {
  if (todoTab.value === 'all') return todoList.value
  return todoList.value.filter(t => t.type === todoTab.value)
})

// ---- store data (static fallback) ----
const storeData = computed(() => {
  const d = overview.value
  // 商户身份显示商户相关数据（待填报、待缴费等）
  if (userStore.isMerchant) {
    return {
      occupancy: d.salesToday || '-',
      openCount: d.salesMonth || '-',
      renovatingCount: d.pendingPayment || '-',
      vacantCount: d.pendingTask || '-'
    }
  }
  // 商管身份显示门店数据
  return {
    occupancy: d.occupancyRate || 78,
    openCount: d.openCount || 156,
    renovatingCount: d.renovatingCount || 12,
    vacantCount: d.vacantCount || 32
  }
})

// 门店概况标签（根据身份显示不同）
const storeLabels = computed(() => {
  if (userStore.isMerchant) {
    return { occupancy: '今日销售', openCount: '本月累计', renovatingCount: '待缴费', vacantCount: '待处理' }
  }
  return { occupancy: '出租率', openCount: '营业中', renovatingCount: '装修中', vacantCount: '空置' }
})

const ringStyle = computed(() => {
  const pct = storeData.value.occupancy
  const deg = (pct / 100) * 360
  if (deg <= 180) {
    return {
      background: 'conic-gradient(#2563EB ' + deg + 'deg, #E8E8F0 ' + deg + 'deg)'
    }
  }
  return {
    background: 'conic-gradient(#2563EB ' + deg + 'deg, #E8E8F0 ' + deg + 'deg)'
  }
})

// ---- lifecycle ----
onMounted(async () => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
  appStore.setStatusBarHeight(sysInfo.statusBarHeight || 0)

  // calculate scrollable area height
  // header height is approximately: statusBar + 44(nav) + greeting(44) + roleScroll(56) + kpiGrid(approx 220) + wave(24) = ~388
  // We compute it dynamically after mount
  calcScrollHeight(sysInfo)

  // 默认选中第一个有权限的工作台
  if (roles.value.length > 0) {
    activeRole.value = roles.value[0].key
  }

  // load data with offline cache (T27)
  // 1. 先展示缓存实现秒开
  var cachedOverview = getCache('home_overview')
  var cachedTodos = getCache('home_todos')
  if (cachedOverview) overview.value = cachedOverview
  if (cachedTodos) todoList.value = cachedTodos

  // 2. 联网则请求新数据
  var online = await isOnline()
  if (online) {
    try {
      // 传递用户类型以获取不同的 KPI 数据
      const userType = userStore.isMerchant ? 'MERCHANT' : 'STAFF'
      const [overviewRes, todosRes] = await Promise.all([
        getOverview({ userType: userType }),
        getTodos()
      ])
      if (overviewRes && overviewRes.data) {
        overview.value = overviewRes.data
        setCache('home_overview', overviewRes.data)
      }
      if (todosRes && todosRes.data) {
        var _todoItems = Array.isArray(todosRes.data) ? todosRes.data : (todosRes.data.list || []); todoList.value = normalizeTodos(_todoItems)
        setCache('home_todos', todoList.value)
      }
    } catch (e) {
      // 请求失败，如无缓存则用静态数据
      if (!cachedTodos) todoList.value = getStaticTodos()
    }
  } else {
    // 断网：用强制缓存（即使过期）
    if (!cachedOverview) {
      var fallbackOv = getCacheForce('home_overview')
      if (fallbackOv) overview.value = fallbackOv
    }
    if (!cachedTodos) {
      var fallbackTd = getCacheForce('home_todos')
      if (fallbackTd) todoList.value = fallbackTd
      else todoList.value = getStaticTodos()
    }
    uni.showToast({ title: '当前无网络，显示缓存数据', icon: 'none' })
  }

  appStore.loadUnreadCount()
})

// 每次页面显示时刷新数据（解决切换身份后数据不更新的问题）
let _unreadTimer = null
onShow(async () => {
  await refreshData()
  // 定期轮询未读消息数（30秒一次），在此页面存活时保持更新
  if (!_unreadTimer) {
    _unreadTimer = setInterval(function() {
      appStore.loadUnreadCount()
    }, 30000)
  }
})

onHide(() => {
  if (_unreadTimer) {
    clearInterval(_unreadTimer)
    _unreadTimer = null
  }
})

onUnmounted(() => {
  if (_unreadTimer) {
    clearInterval(_unreadTimer)
    _unreadTimer = null
  }
})

// 刷新工作台数据
async function refreshData() {
  // 同步 activeRole 与 store 中的身份
  const newRole = userStore.activeIdentity || (userStore.isMerchant ? 'merchant' : 'property')
  const roleChanged = activeRole.value !== newRole

  // 如果角色变化，清除旧缓存数据
  if (roleChanged) {
    activeRole.value = newRole
    overview.value = {}
    todoList.value = []
    removeCache('home_overview')
    removeCache('home_todos')
  }

  // 刷新未读数量
  appStore.loadUnreadCount()

  // 联网时刷新数据
  var online = await isOnline()
  if (online) {
    try {
      // 传递用户类型以获取不同的 KPI 数据
      const userType = userStore.isMerchant ? 'MERCHANT' : 'STAFF'
      const [overviewRes, todosRes] = await Promise.all([
        getOverview({ userType: userType }),
        getTodos()
      ])
      if (overviewRes && overviewRes.data) {
        overview.value = overviewRes.data
        setCache('home_overview', overviewRes.data)
      }
      if (todosRes && todosRes.data) {
        var _todoItems = Array.isArray(todosRes.data) ? todosRes.data : (todosRes.data.list || []); todoList.value = normalizeTodos(_todoItems)
        setCache('home_todos', todoList.value)
      }
    } catch (e) {
      console.error('刷新工作台数据失败', e)
    }
  }
}

function calcScrollHeight(sysInfo) {
  const screenH = sysInfo.screenHeight || sysInfo.windowHeight || 750
  const tabBarH = 50 // default tabbar height
  // brand header approximate height:
  // statusBar + greetingRow(88rpx) + roleScroll(72rpx) + kpiGrid(260rpx) + wave(48rpx) + paddings
  // Convert rpx to px: 1rpx = screenWidth / 750
  const ratio = sysInfo.screenWidth / 750
  const headerContentRpx = 88 + 72 + 260 + 48 + 64 // ~532rpx for content inside header
  const headerPx = statusBarPx.value + (headerContentRpx * ratio)
  scrollHeight.value = screenH - headerPx - tabBarH
  // ensure minimum reasonable height
  if (scrollHeight.value < 300) {
    scrollHeight.value = screenH * 0.5
  }
}

function normalizeTodos(list) {
  if (!Array.isArray(list)) return []
  return list.map(function(item) {
    var category = item.category || ''
    var isOverdue = item.isOverdue || false
    var type = 'task'
    var color = 'primary'
    var badge = ''
    var badgeType = 'info'

    if (category === 'overdue' || isOverdue) {
      color = 'danger'
      badge = '逾期'
      badgeType = 'danger'
      type = 'overdue'
    } else if (category === 'expiring') {
      color = 'warning'
      badge = '即将到期'
      badgeType = 'warning'
      type = 'overdue'
    } else if (category === 'approval') {
      color = 'warning'
      badge = '待审批'
      badgeType = 'warning'
      type = 'approval'
    } else if (category === 'rejected') {
      color = 'danger'
      badge = '被驳回'
      badgeType = 'danger'
      type = 'approval'
    } else {
      badge = '处理中'
      badgeType = 'primary'
      type = 'task'
    }

    return {
      title: item.title || item.name || '待办事项',
      desc: item.description || item.content || item.bizNo || '',
      badge: badge,
      badgeType: badgeType,
      color: color,
      type: type,
      link: item.link || '',
      id: item.id
    }
  })
}

function getStaticTodos() {
  return [
    { title: 'A区3楼消防设施巡检', desc: '工单 #WO20260304001 - 需现场核查', badge: '紧急', badgeType: 'danger', color: 'danger', type: 'overdue' },
    { title: '合同审批 - 星巴克B区店', desc: '合同编号 HT-2026-0089', badge: '审批', badgeType: 'warning', color: 'warning', type: 'approval' },
    { title: 'B区2楼空调维修', desc: '工单 #WO20260303015 - 商户报修', badge: '处理中', badgeType: 'primary', color: 'primary', type: 'task' },
    { title: '装修验收 - ZARA门店', desc: '计划验收日期: 2026-03-05', badge: '待验收', badgeType: 'success', color: 'success', type: 'task' },
    { title: '账单确认 - 3月物业费', desc: '涉及商户 86 家，总金额 ¥126,800', badge: '审批', badgeType: 'warning', color: 'warning', type: 'approval' },
    { title: 'C区电梯年检到期', desc: '工单 #WO20260302008 - 已逾期2天', badge: '逾期', badgeType: 'danger', color: 'danger', type: 'overdue' },
    { title: '招商意向确认 - 优衣库', desc: '意向编号 YX-2026-0042', badge: '审批', badgeType: 'warning', color: 'warning', type: 'approval' },
    { title: '门店开业筹备 - 名创优品', desc: '预计开业: 2026-03-10', badge: '处理中', badgeType: 'primary', color: 'primary', type: 'task' }
  ]
}

// ---- actions ----
async function switchRole(role) {
  activeRole.value = role
  // 切换身份时更新 store 并刷新数据
  userStore.switchIdentity(role)
  // 刷新工作台数据
  await refreshData()
}

function switchTodoTab(tab) {
  todoTab.value = tab
}

function navigateTo(url) {
  // check if url is a tabBar page
  var tabPages = ['/pages/home/index', '/pages/workorder/list', '/pages/message/index', '/pages/profile/index']
  if (tabPages.indexOf(url) >= 0) {
    uni.switchTab({ url: url })
  } else {
    uni.navigateTo({ url: url })
  }
}

function goToMessages() {
  uni.switchTab({ url: '/pages/message/index' })
}

// 显示商户选择器
function showMerchantPicker() {
  if (!userStore.merchantList || userStore.merchantList.length <= 1) {
    return
  }
  const merchantNames = userStore.merchantList.map((m, idx) => {
    let label = m.merchantName
    if (m.contracts && m.contracts.length > 0) {
      label += ' - ' + m.contracts[0].contractNo
    }
    return label
  })
  uni.showActionSheet({
    itemList: merchantNames,
    success: (res) => {
      const selected = userStore.merchantList[res.tapIndex]
      userStore.switchMerchant(selected)
    }
  })
}

// 将后端 link（PC 前端路由）映射为小程序页面路径
function resolveMiniLink(link) {
  if (!link) return ''
  var idMatch = link.match(/[?&]id=([^&]+)/)
  var id = idMatch ? idMatch[1] : ''
  if (link.includes('workflow/todo') || link.includes('workflow/done')) {
    return '/pages/workorder/list'
  }
  if ((link.includes('workorder') || link.includes('work-order')) && id) {
    return '/pagesWorkorder/workorder/detail?id=' + id
  }
  if (link.includes('workorder') || link.includes('work-order')) {
    return '/pages/workorder/list'
  }
  if (link.includes('/contract') && id) {
    return '/pagesBusiness/contract/list'
  }
  if (link.includes('/intention') && id) {
    return '/pagesBusiness/intention/detail?id=' + id
  }
  if (link.includes('/renovation') && id) {
    return '/pagesBusiness/renovation/detail?id=' + id
  }
  if (link.includes('/billing') || link.includes('/payment')) {
    return '/pagesBusiness/finance/overview'
  }
  return ''
}

function handleTodoClick(item) {
  if (item.link) {
    var miniUrl = resolveMiniLink(item.link)
    if (miniUrl) {
      navigateTo(miniUrl)
    }
  }
}

function onScrollToLower() {
  // reserved for future pagination
}

// pull down refresh support
onPullDownRefresh(async () => {
  try {
    const [overviewRes, todosRes] = await Promise.all([
      getOverview(),
      getTodos()
    ])
    if (overviewRes && overviewRes.data) overview.value = overviewRes.data
    if (todosRes && todosRes.data) {
      var _pullItems = Array.isArray(todosRes.data) ? todosRes.data : (todosRes.data.list || [])
      todoList.value = normalizeTodos(_pullItems)
    }
    appStore.loadUnreadCount()
  } catch (e) {
    // silent
  }
  uni.stopPullDownRefresh()
})

</script>

<style lang="scss" scoped>
/* ========== Page ========== */
.home-page {
  min-height: 100vh;
  background: $bg-page;
  position: relative;
}

/* ========== Brand Header ========== */
.brand-header {
  position: relative;
  background: linear-gradient(135deg, #2563EB 0%, #3B82F6 50%, #60A5FA 100%);
  padding-bottom: 48rpx;
  overflow: hidden;
  z-index: 1;
}

/* 风格C - 毛玻璃装饰 */
.brand-header::before {
  content: '';
  position: absolute;
  top: -50%;
  right: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255,255,255,0.1) 0%, transparent 50%);
  pointer-events: none;
}

/* decorative circles */
.decor-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
  pointer-events: none;
}
.decor-circle--1 {
  width: 300rpx;
  height: 300rpx;
  top: -80rpx;
  right: -60rpx;
}
.decor-circle--2 {
  width: 200rpx;
  height: 200rpx;
  top: 160rpx;
  left: -40rpx;
}
.decor-circle--3 {
  width: 120rpx;
  height: 120rpx;
  bottom: 60rpx;
  right: 80rpx;
  background: rgba(255, 255, 255, 0.04);
}

/* wave transition */
.wave-transition {
  position: absolute;
  bottom: -2rpx;
  left: 0;
  width: 100%;
  height: 48rpx;
  background: $bg-page;
  border-radius: 24rpx 24rpx 0 0;
  z-index: 2;
}

/* greeting row */
.header-greeting {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 24rpx 32rpx 16rpx;
  position: relative;
  z-index: 3;
}

.greeting-left {
  display: flex;
  flex-direction: column;
}

.greeting-text {
  font-size: 34rpx;
  font-weight: bold;
  color: #FFFFFF;
  line-height: 1.3;
}

.greeting-date {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.7);
  margin-top: 6rpx;
  line-height: 1.4;
}

.greeting-right {
  padding: 8rpx;
}

.bell-wrap {
  position: relative;
  width: 56rpx;
  height: 56rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bell-icon {
  font-size: 40rpx;
}

.bell-badge {
  position: absolute;
  top: -4rpx;
  right: -8rpx;
  min-width: 32rpx;
  height: 32rpx;
  background: #FF4757;
  border-radius: 16rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 8rpx;
  border: 2rpx solid #FFFFFF;
}

.bell-badge-text {
  font-size: 18rpx;
  color: #FFFFFF;
  font-weight: bold;
  line-height: 1;
}

/* role selector */
.role-scroll {
  position: relative;
  z-index: 3;
  white-space: nowrap;
  padding: 0 32rpx;
  margin-bottom: 20rpx;
}

.role-list {
  display: inline-flex;
  gap: 16rpx;
}

.role-capsule {
  display: inline-flex;
  align-items: center;
  padding: 10rpx 24rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.2);
  transition: all 0.2s;
  flex-shrink: 0;
}

.role-capsule--active {
  background: #FFFFFF;
  border-color: #FFFFFF;
  box-shadow: 0 4rpx 16rpx rgba(43, 90, 237, 0.2);
}

.role-capsule__icon {
  font-size: 28rpx;
  margin-right: 6rpx;
}

.role-capsule__label {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.9);
  font-weight: 500;
}

.role-capsule--active .role-capsule__label {
  color: #2563EB;
}

/* ========== Merchant Card ========== */
.merchant-card {
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 16px;
  padding: 24rpx;
  margin: 24rpx 24rpx 16rpx;
}

.merchant-info {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.merchant-avatar {
  width: 80rpx;
  height: 80rpx;
  background: rgba(255, 255, 255, 0.25);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36rpx;
  flex-shrink: 0;
}

.merchant-detail {
  flex: 1;
  min-width: 0;
}

.merchant-name-wrap {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 6rpx;
}

.merchant-name {
  font-size: 34rpx;
  font-weight: 700;
  color: #fff;
}

.merchant-tag {
  font-size: 20rpx;
  color: rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.2);
  padding: 2rpx 10rpx;
  border-radius: 6rpx;
}

.merchant-meta {
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.75);
}

.merchant-switch {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1px solid rgba(255, 255, 255, 0.2);
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.9);
}

.merchant-switch-arrow {
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.7);
}

/* KPI grid */
.kpi-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16rpx;
  padding: 0 32rpx;
  margin-bottom: 12rpx; /* 与功能区的边界 */
  position: relative;
  z-index: 3;
}

/* 风格C - KPI卡片玻璃效果 */
.kpi-grid .kpi-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20rpx);
  -webkit-backdrop-filter: blur(20rpx);
  border-radius: 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.08);
}

.kpi-grid--merchant {
  margin-top: 16rpx;
}

/* 商户合同信息卡片 */
.merchant-contract-card {
  background: #fff;
  margin: 24rpx;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  overflow: hidden;
}

.contract-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 24rpx 16rpx;
  border-bottom: 1px solid #f5f5f5;
}

.contract-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #333;
}

.contract-status {
  font-size: 24rpx;
  color: #00C853;
  background: rgba(0,200,83,0.1);
  padding: 4rpx 16rpx;
  border-radius: 6rpx;
}

.contract-row {
  display: flex;
  justify-content: space-between;
  padding: 20rpx 24rpx;
  border-bottom: 1px solid #f9f9f9;
}

.contract-row:last-child {
  border-bottom: none;
}

.contract-label {
  color: #999;
  font-size: 26rpx;
}

.contract-value {
  color: #333;
  font-size: 26rpx;
  font-weight: 500;
}

/* ========== Content Area ========== */
.content-scroll {
  position: relative;
  z-index: 2;
}

/* section card */
.section-card {
  background: #FFFFFF;
  border-radius: $radius-md;
  margin: 0 24rpx 16rpx;
  padding: 24rpx;
  box-shadow: $shadow-card;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.section-title-wrap {
  display: flex;
  align-items: center;
}

.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: $text-primary;
}

.section-link {
  font-size: 24rpx;
  color: $brand-primary;
}

/* quick actions */
.quick-actions {
  margin-top: 8rpx;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16rpx;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20rpx 8rpx;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 24rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.4);
}

.quick-label {
  font-size: 22rpx;
  color: $text-primary;
  text-align: center;
  margin-top: 8rpx;
}

/* todo tabs */
.todo-tabs {
  display: flex;
  gap: 8rpx;
  margin-bottom: 24rpx;
  flex-wrap: nowrap;
  overflow-x: auto;
}

.todo-tab {
  display: flex;
  align-items: center;
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
  background: $bg-page;
  flex-shrink: 0;
}

.todo-tab--active {
  background: rgba(43, 90, 237, 0.1);
}

.todo-tab__text {
  font-size: 24rpx;
  color: $text-secondary;
}

.todo-tab--active .todo-tab__text {
  color: $brand-primary;
  font-weight: 500;
}

.todo-tab__badge {
  min-width: 28rpx;
  height: 28rpx;
  border-radius: 14rpx;
  background: $brand-primary;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-left: 8rpx;
  padding: 0 8rpx;
}

.todo-tab--active .todo-tab__badge {
  background: $brand-primary;
}

.todo-tab__badge-text {
  font-size: 18rpx;
  color: #FFFFFF;
  line-height: 1;
}

/* todo empty */
.todo-empty {
  text-align: center;
  padding: 48rpx 0;
}

.todo-empty__text {
  font-size: 26rpx;
  color: $text-muted;
}

/* ========== Store Overview ========== */
.store-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16rpx;
  text-align: center;
}

.store-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.store-value {
  font-size: 40rpx;
  font-weight: bold;
  line-height: 1.2;
  margin-bottom: 8rpx;
}

.store-value--success {
  color: $color-success;
}
.store-value--warning {
  color: $color-warning;
}
.store-value--info {
  color: $color-info;
}

.store-label {
  font-size: 22rpx;
  color: $text-secondary;
}

/* ring chart */
.ring-wrap {
  position: relative;
  width: 80rpx;
  height: 80rpx;
  margin-bottom: 8rpx;
}

.ring-bg {
  width: 80rpx;
  height: 80rpx;
  border-radius: 50%;
  overflow: hidden;
  position: relative;
}

.ring-fill {
  width: 100%;
  height: 100%;
  border-radius: 50%;
}

.ring-text {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  font-size: 20rpx;
  font-weight: bold;
  color: $brand-primary;
  background: #FFFFFF;
  width: 56rpx;
  height: 56rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
}

/* bottom spacer */
.bottom-spacer {
  height: 32rpx;
}
</style>
