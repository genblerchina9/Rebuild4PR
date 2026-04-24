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

      <!-- KPI cards 2x2 grid - 与蓝色背景重叠 -->
      <view class="kpi-grid" :class="{ 'kpi-grid--merchant': userStore.isMerchant }">
        <KpiCard
          v-for="(kpi, idx) in currentKpiList"
          :key="idx"
          :value="kpi.value"
          :label="kpi.label"
          :trend="kpi.trend"
          :color="kpi.color || 'blue'"
        />
      </view>

      <!-- wave transition -->
      <view class="wave-transition"></view>
    </view>

    <!-- ========== Content Area ========== -->
    <view class="content-area">
      <!-- 商户合同信息卡片 - 移到 content-area 内部避免被遮挡 -->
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
      <!-- quick actions card -->
      <view class="section-card quick-actions">
        <view class="section-header">
          <view class="section-title-wrap">
            <AppIcon name="pool" size="small" bg-color="rgba(43,90,237,0.1)" icon-color="#155DFC" />
            <text class="section-title">常用功能</text>
          </view>
        </view>
        <view class="quick-grid">
          <view
            v-for="action in quickActions"
            :key="action.label"
            class="quick-item"
            @click="navigateTo(action.url)"
          >
            <AppIcon :name="action.iconName" :bg-color="action.bg" :icon-color="action.iconColor" size="medium" />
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
    </view>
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
const isFirstLoad = ref(true)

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

// 商户 KPI 数据（从 overview API 获取）
const merchantKpiList = computed(function() {
  const d = overview.value || {}
  return [
    { value: d.salesToday || '-', label: '今日销售(元)', trend: '待填报', color: 'blue' },
    { value: d.salesMonth || '-', label: '本月累计', trend: '', color: 'dark' },
    { value: d.renovationProgress || '-', label: '装修进度', trend: '', color: 'dark' },
    { value: d.pendingTask || '-', label: '待处理', trend: '', color: 'green' }
  ]
})

// 物业角色 KPI：从 API overview.kpi 获取真实数据
const propertyKpiList = computed(function() {
  var kpi = (overview.value && overview.value.kpi) || {}
  return [
    { value: kpi.pendingWorkOrders != null ? String(kpi.pendingWorkOrders) : '-', label: '待处理工单', trend: '', color: 'blue' },
    { value: kpi.urgentWorkOrders != null ? String(kpi.urgentWorkOrders) : '-', label: '紧急工单', trend: '需优先处理', color: 'red' },
    { value: kpi.todayWorkOrders != null ? String(kpi.todayWorkOrders) : '-', label: '今日新建', trend: '', color: 'dark' },
    { value: kpi.overdueWorkOrders != null ? String(kpi.overdueWorkOrders) : '-', label: '超时工单', trend: '', color: 'green' }
  ]
})

// 招商角色 KPI：从 API overview.kpi 获取真实数据
const leasingKpiList = computed(function() {
  var kpi = (overview.value && overview.value.kpi) || {}
  return [
    { value: kpi.signingRate != null ? (kpi.signingRate + '%') : '-', label: '签约率', trend: '', color: 'blue' },
    { value: kpi.activeIntentions != null ? String(kpi.activeIntentions) : '-', label: '活跃意向', trend: '', color: 'green' },
    { value: kpi.newContractsThisMonth != null ? String(kpi.newContractsThisMonth) : '-', label: '本月新签', trend: '', color: 'dark' },
    { value: kpi.vacantShops != null ? String(kpi.vacantShops) : '-', label: '空置铺位', trend: '', color: 'green' }
  ]
})

// 运营角色 KPI：从 API overview.kpi 获取真实数据
const operationKpiList = computed(function() {
  var kpi = (overview.value && overview.value.kpi) || {}
  return [
    { value: kpi.operatingMerchants != null ? String(kpi.operatingMerchants) : '-', label: '在营商户', trend: '', color: 'blue' },
    { value: kpi.renovatingCount != null ? String(kpi.renovatingCount) : '-', label: '装修中', trend: '', color: 'red' },
    { value: kpi.monthlySales != null ? (kpi.monthlySales + '万') : '-', label: '本月销售', trend: '', color: 'dark' },
    { value: kpi.openingRate != null ? (kpi.openingRate + '%') : '-', label: '开业率', trend: '', color: 'green' }
  ]
})

// 财务角色 KPI：从 API overview.kpi 获取真实数据
const financeKpiList = computed(function() {
  var kpi = (overview.value && overview.value.kpi) || {}
  return [
    { value: kpi.monthlyReceivable != null ? (kpi.monthlyReceivable + '万') : '-', label: '本月应收', trend: '', color: 'blue' },
    { value: kpi.overdueAmount != null ? (kpi.overdueAmount + '万') : '-', label: '逾期金额', trend: '', color: 'red' },
    { value: kpi.monthlyReceived != null ? (kpi.monthlyReceived + '万') : '-', label: '已收金额', trend: '', color: 'dark' },
    { value: kpi.collectionRate != null ? (kpi.collectionRate + '%') : '-', label: '收缴率', trend: '', color: 'green' }
  ]
})

const currentKpiList = computed(function() {
  // 商户身份使用动态数据
  if (userStore.isMerchant) {
    return merchantKpiList.value
  }
  // 根据角色选择对应的 KPI 数据源
  if (activeRole.value === 'property') {
    return propertyKpiList.value
  }
  if (activeRole.value === 'leasing') {
    return leasingKpiList.value
  }
  if (activeRole.value === 'operation') {
    return operationKpiList.value
  }
  if (activeRole.value === 'finance') {
    return financeKpiList.value
  }
  // 默认返回物业数据
  return propertyKpiList.value
})

// ---- quick actions (2 rows x 4) ----
const staffQuickActions = [
  { iconName: 'add', label: '创建工单', bg: '#EFF6FF', iconColor: '#155DFC', url: '/pagesWorkorder/workorder/create', perm: 'mobile:workbench:property' },
  { iconName: 'approval', label: '审批任务', bg: '#FAF5FF', iconColor: '#9333EA', url: '/pagesApproval/approval/list' },
  { iconName: 'intention', label: '招商意向', bg: '#FFF7ED', iconColor: '#EA580C', url: '/pagesBusiness/intention/list', perm: 'mobile:workbench:leasing' },
  { iconName: 'contract', label: '合同管理', bg: '#ECFDF5', iconColor: '#10B981', url: '/pagesBusiness/contract/list', perm: 'mobile:workbench:leasing' },
  { iconName: 'renovation', label: '开业筹备', bg: '#FFFBEB', iconColor: '#F59E0B', url: '/pagesBusiness/renovation/list', perm: 'mobile:workbench:operation' },
  { iconName: 'finance', label: '收付管理', bg: '#FFF1F2', iconColor: '#EF4444', url: '/pagesBusiness/finance/overview', perm: 'mobile:workbench:finance' },
  { iconName: 'pool', label: '工单池', bg: '#ECFEFF', iconColor: '#06B6D4', url: '/pages/workorder/list', perm: 'mobile:workbench:property' },
  { iconName: 'message', label: '消息中心', bg: '#EEF2FF', iconColor: '#6366F1', url: '/pages/message/index' }
]

const merchantQuickActions = [
  { iconName: 'sales', label: '销售填报', bg: '#FFF3E0', iconColor: '#F59E0B', url: '/pagesOperation/sales/index' },
  { iconName: 'renovation', label: '装修进度', bg: '#E8F5E9', iconColor: '#10B981', url: '/pagesBusiness/renovation/list' },
  { iconName: 'termination', label: '退场进度', bg: '#E3F2FD', iconColor: '#3B82F6', url: '/pagesOperation/termination/list' },
  { iconName: 'payment', label: '缴费查询', bg: '#FCE4EC', iconColor: '#EF4444', url: '/pagesBusiness/finance/overview' },
  { iconName: 'deposit', label: '我的保证金', bg: '#FFF7ED', iconColor: '#EA580C', url: '/pagesBusiness/deposit/list' },
  { iconName: 'finance', label: '申请开票', bg: '#FFF7ED', iconColor: '#EA580C', url: '/pagesBusiness/invoice/request' }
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
      const merchantId = userStore.isMerchant ? userStore.merchantId : null
      const [overviewRes, todosRes] = await Promise.all([
        getOverview(merchantId ? { userType, merchantId } : { userType }),
        getTodos(merchantId ? { userType, merchantId } : { userType })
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
  // 首次加载时 onMounted 已在请求数据，跳过避免重复
  if (isFirstLoad.value) {
    isFirstLoad.value = false
  } else {
    await refreshData()
  }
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
      const merchantId = userStore.isMerchant ? userStore.merchantId : null
      const [overviewRes, todosRes] = await Promise.all([
        getOverview(merchantId ? { userType, merchantId } : { userType }),
        getTodos(merchantId ? { userType, merchantId } : { userType })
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
  var queryId = idMatch ? idMatch[1] : ''

  // taskId 参数（工作流任务 ID）
  var taskIdMatch = link.match(/[?&]taskId=([^&]+)/)
  var taskId = taskIdMatch ? taskIdMatch[1] : ''

  // RESTful 路径中的 id (如 /bill/detail/123)
  var restfulMatch = link.match(/\/(\w+)\/detail\/(\d+)/)
  var restfulId = restfulMatch ? restfulMatch[2] : ''

  // 账单审批：/bill/detail/{bizId}?taskId={taskId} → 审批详情页（需要 taskId）
  if (link.includes('/bill/detail/') && taskId) {
    return '/pagesApproval/approval/detail?id=' + taskId
  }
  // 工作流审批任务
  if (link.includes('workflow/todo') || link.includes('workflow/done')) {
    return '/pagesApproval/approval/list'
  }
  if ((link.includes('workorder') || link.includes('work-order')) && (queryId || restfulId)) {
    return '/pagesWorkorder/workorder/detail?id=' + (queryId || restfulId)
  }
  if (link.includes('workorder') || link.includes('work-order')) {
    return '/pages/workorder/list'
  }
  if (link.includes('/contract') && queryId) {
    return '/pagesBusiness/contract/list'
  }
  if (link.includes('/intention') && queryId) {
    return '/pagesBusiness/intention/detail?id=' + queryId
  }
  if (link.includes('/renovation') && queryId) {
    return '/pagesBusiness/renovation/detail?id=' + queryId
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
    const userType = userStore.isMerchant ? 'MERCHANT' : 'STAFF'
    const merchantId = userStore.isMerchant ? userStore.merchantId : null
    const [overviewRes, todosRes] = await Promise.all([
      getOverview(merchantId ? { userType, merchantId } : { userType }),
      getTodos(merchantId ? { userType, merchantId } : { userType })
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
  background: linear-gradient(151.78deg, #155DFC 0%, #193CB8 100%);
  padding-bottom: 80rpx;
  overflow: visible;
  z-index: 1;
  border-radius: 0 0 48rpx 48rpx;
  box-shadow: 0 20rpx 30rpx 0 rgba(0, 0, 0, 0.1), 0 8rpx 12rpx 0 rgba(0, 0, 0, 0.1);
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
  height: 24rpx;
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

.role-capsule--active .role-capsule__icon {
  filter: none;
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
  margin-top: 20rpx;
  margin-bottom: 16rpx;
  position: relative;
  z-index: 10;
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

/* 商户合同信息卡片 - 移到 content-area 内部 */
.merchant-contract-card {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(20rpx);
  -webkit-backdrop-filter: blur(20rpx);
  margin: 0 32rpx 32rpx;
  border-radius: 32rpx;
  box-shadow: 0 2rpx 6rpx 0 rgba(0, 0, 0, 0.1), 0 2rpx 4rpx 0 rgba(0, 0, 0, 0.1);
  border: 2rpx solid rgba(255, 255, 255, 0.5);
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
.content-area {
  position: relative;
  z-index: 2;
  padding-bottom: 32rpx;
}

/* section card */
.section-card {
  background: rgba(255, 255, 255, 0.9);
  border-radius: 32rpx;
  margin: 0 32rpx 32rpx;
  padding: 42rpx;
  box-shadow: 0 2rpx 6rpx 0 rgba(0, 0, 0, 0.1), 0 2rpx 4rpx 0 rgba(0, 0, 0, 0.1);
  border: 2rpx solid rgba(255, 255, 255, 0.5);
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
  padding: 42rpx 42rpx 32rpx;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16rpx 16rpx;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 0;
  background: transparent;
  border-radius: 0;
  border: none;
}

.quick-label {
  font-size: 24rpx;
  color: #45556C;
  text-align: center;
  margin-top: 16rpx;
  font-weight: 500;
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
  padding: 8rpx 24rpx;
  border-radius: 999rpx;
  background: #F1F5F9;
  flex-shrink: 0;
}

.todo-tab--active {
  background: #1D293D;
}

.todo-tab__text {
  font-size: 24rpx;
  color: #62748E;
}

.todo-tab--active .todo-tab__text {
  color: #FFFFFF;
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
