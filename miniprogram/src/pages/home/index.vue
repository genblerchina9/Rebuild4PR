<template>
  <view class="home-page">
    <!-- ========== 渐变头部 ========== -->
    <view class="grad-head" :class="{ 'grad-head--merchant': userStore.isMerchant }" :style="{ paddingTop: statusBarPx + 'px' }">
      <view class="decor-circle decor-circle--1"></view>
      <view class="decor-circle decor-circle--2"></view>

      <view class="top-row">
        <!-- 商管：问候 -->
        <view v-if="!userStore.isMerchant" class="head-left">
          <view class="loc">
            <AppIcon name="location" color="#FFFFFF" :size="32" />
            <text class="loc-text">{{ projectName }}</text>
          </view>
          <view class="greet">{{ greeting }}，{{ displayName }}</view>
          <view class="greet-sub">{{ currentDate }}</view>
        </view>
        <!-- 商户：商户信息 -->
        <view v-else class="head-left">
          <view class="merchant-row">
            <view class="m-avatar">
              <AppIcon name="shop" color="#2563EB" :size="48" />
            </view>
            <view class="m-detail">
              <view class="m-name">{{ userStore.merchantName }}</view>
              <view class="m-shop">{{ userStore.shopInfo }}</view>
            </view>
          </view>
        </view>

        <view class="bell" @click="goToMessages">
          <AppIcon name="bell" color="#FFFFFF" :size="44" />
          <view v-if="appStore.unreadCount > 0" class="bell-dot"></view>
        </view>
      </view>

      <!-- 角色切换（商管） -->
      <scroll-view v-if="!userStore.isMerchant" scroll-x class="role-scroll" :show-scrollbar="false">
        <view class="role-list">
          <view
            v-for="role in roles"
            :key="role.key"
            :class="['role-capsule', { 'role-capsule--active': activeRole === role.key }]"
            @click="switchRole(role.key)"
          >
            <AppIcon class="role-capsule__icon" :name="role.icon" :color="activeRole === role.key ? '#2563EB' : 'rgba(255,255,255,0.85)'" :size="28" />
            <text class="role-capsule__label">{{ role.label }}</text>
          </view>
        </view>
      </scroll-view>

      <!-- 多商户切换（商户） -->
      <view v-if="userStore.isMerchant && userStore.merchantCount > 1" class="merchant-switch" @click="showMerchantPicker">
        <text>切换商户 ({{ userStore.merchantCount }})</text>
        <AppIcon name="arrowRight" color="rgba(255,255,255,0.85)" :size="28" />
      </view>
    </view>

    <!-- ========== 双色大功能卡（浮在头部下方） ========== -->
    <view class="feat-row">
      <view
        v-for="(card, idx) in featureCards"
        :key="idx"
        :class="['feat', 'feat--' + card.grad]"
        @click="navigateTo(card.url)"
      >
        <view class="feat-top">
          <view class="feat-icon-wrap">
            <AppIcon :name="card.icon" color="#FFFFFF" :size="56" />
          </view>
          <view class="feat-text">
            <text class="feat-title">{{ card.title }}</text>
            <text class="feat-sub">{{ card.sub }}</text>
          </view>
        </view>
        <view class="feat-bottom">
          <text class="feat-num">{{ card.num }}</text>
          <view class="feat-btn">
            <text>{{ card.btn }}</text>
            <AppIcon name="arrowRight" color="#FFFFFF" :size="28" />
          </view>
        </view>
        <view class="feat-bg">
          <AppIcon :name="card.icon" color="rgba(255,255,255,0.35)" :size="112" />
        </view>
      </view>
    </view>

    <!-- ========== 商户合同状态卡 ========== -->
    <view v-if="userStore.isMerchant" class="contract-card">
      <view class="contract-top">
        <view>
          <text class="contract-label">当前合同</text>
          <text class="contract-no">{{ userStore.contractNo || '-' }}</text>
        </view>
        <view class="contract-right">
          <text class="contract-label">月租金</text>
          <text class="contract-rent">¥{{ rentDisplay }}</text>
        </view>
      </view>
      <view class="contract-stats">
        <view class="cstat">
          <text class="cstat-num cstat-blue">{{ contractDays }}</text>
          <text class="cstat-lab">剩余天数</text>
        </view>
        <view class="cstat-div"></view>
        <view class="cstat">
          <text class="cstat-num cstat-green">{{ depositDisplay }}</text>
          <text class="cstat-lab">保证金</text>
        </view>
        <view class="cstat-div"></view>
        <view class="cstat">
          <text class="cstat-num cstat-orange">{{ billDisplay }}</text>
          <text class="cstat-lab">待缴账单</text>
        </view>
      </view>
    </view>

    <!-- ========== 单色线性图标网格 ========== -->
    <view class="grid-card">
      <view class="grid">
        <view
          v-for="action in quickActions"
          :key="action.label"
          class="gcell"
          @click="navigateTo(action.url)"
        >
          <view class="gicon" :style="{ background: action.bg || '#F2F2F7' }">
            <AppIcon :name="action.iconName" :color="action.iconColor || '#2563EB'" :size="52" />
          </view>
          <text class="glabel">{{ action.label }}</text>
        </view>
      </view>
    </view>

    <!-- ========== 概况 Banner ========== -->
    <view class="banner" :class="{ 'banner--orange': userStore.isMerchant }">
      <view class="banner-main">
        <text class="banner-title">{{ userStore.isMerchant ? '本周营业概况' : '园区运营概况' }}</text>
        <text class="banner-desc">{{ bannerDesc }}</text>
        <view v-if="!userStore.isMerchant" class="banner-stats">
          <view class="bstat">
            <text class="bstat-num">{{ storeData.occupancy }}{{ userStore.isMerchant ? '' : '%' }}</text>
            <text class="bstat-lab">{{ storeLabels.occupancy }}</text>
          </view>
          <view class="bstat">
            <text class="bstat-num">{{ storeData.renovatingCount }}</text>
            <text class="bstat-lab">{{ storeLabels.renovatingCount }}</text>
          </view>
          <view class="bstat">
            <text class="bstat-num">{{ storeData.vacantCount }}</text>
            <text class="bstat-lab">{{ storeLabels.vacantCount }}</text>
          </view>
        </view>
      </view>
      <view class="banner-emoji">
        <AppIcon :name="userStore.isMerchant ? 'sales' : 'building'" color="rgba(255,255,255,0.28)" :size="112" />
      </view>
    </view>

    <!-- ========== 待办列表 ========== -->
    <view class="sec">
      <view class="sec-head">
        <view class="sec-title-wrap">
          <view class="sec-bar"></view>
          <text class="sec-title">{{ userStore.isMerchant ? '待办提醒' : '待办事项' }}</text>
        </view>
        <view class="sec-more" @click="navigateTo('/pagesApproval/approval/list')">
          <text>全部</text>
          <AppIcon name="arrowRight" color="#C7C7CC" :size="24" />
        </view>
      </view>

      <!-- todo tabs -->
      <scroll-view scroll-x class="todo-tabs" :show-scrollbar="false">
        <view class="todo-tabs-inner">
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
      </scroll-view>

      <view class="todo">
        <view
          v-for="(item, idx) in filteredTodos"
          :key="idx"
          class="titem"
          @click="handleTodoClick(item)"
        >
          <view class="tici" :style="{ background: todoIconBg(item.badgeType) }">
            <AppIcon :name="todoIconName(item)" :color="todoIconColor(item.badgeType)" :size="36" />
          </view>
          <view class="ttxt">
            <text class="ttitle">{{ item.title }}</text>
            <text class="tsub">{{ item.desc }}</text>
          </view>
          <view :class="['tbadge', 'tbadge--' + item.badgeType]">
            <text class="tbadge-text">{{ item.badge }}</text>
          </view>
        </view>
        <view v-if="filteredTodos.length === 0" class="todo-empty">
          <text class="todo-empty__text">暂无待办事项</text>
        </view>
      </view>
    </view>

    <view class="bottom-spacer"></view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { onShow, onHide } from '@dcloudio/uni-app'
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { getOverview, getTodos } from '@/api/dashboard'
import { setCache, getCache, getCacheForce, isOnline, removeCache } from '@/utils/cache'
import { safeNavigate } from '@/utils/navigate'

const userStore = useUserStore()
const appStore = useAppStore()

// 项目名称
const projectName = computed(() => userStore.orgName || '新光天地购物中心')

// 当前合同面积
const currentContractArea = computed(function() {
  const contract = userStore.currentContract
  if (contract && contract.area) {
    return contract.area + '㎡'
  }
  return ''
})

// 商户合同相关展示数据
const rentDisplay = computed(() => {
  const c = userStore.currentContract
  if (c && c.monthlyRent != null) return c.monthlyRent
  return '-'
})
const depositDisplay = computed(() => {
  const d = overview.value || {}
  return d.depositBalance != null ? ('¥' + d.depositBalance) : '¥0'
})
const billDisplay = computed(() => {
  const d = overview.value || {}
  if (d.pendingPaymentAmount != null) return ('¥' + d.pendingPaymentAmount)
  return d.pendingPayment != null ? d.pendingPayment : '-'
})
const contractDays = computed(() => {
  const d = overview.value || {}
  return d.contractRemainingDays != null ? d.contractRemainingDays : '-'
})
const bannerDesc = computed(() => {
  const d = overview.value || {}
  if (userStore.isMerchant) {
    return '日均销售 ' + (d.salesToday || '¥0') + ' · 保持每日填报'
  }
  return (d.occupancyRate != null ? ('出租率 ' + d.occupancyRate + '%') : '出租率 -') +
    ' · ' + (d.openCount != null ? (d.openCount + ' 家营业中') : '')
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
  { key: 'property', icon: 'setting', label: '物业', perm: 'mobile:workbench:property' },
  { key: 'operation', icon: 'renovation', label: '营运', perm: 'mobile:workbench:operation' },
  { key: 'finance', icon: 'finance', label: '财务', perm: 'mobile:workbench:finance' },
  { key: 'leasing', icon: 'list', label: '招商', perm: 'mobile:workbench:leasing' },
  { key: 'merchant', icon: 'shop', label: '商户', perm: '__merchant__' }
]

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

// ---- 双色大功能卡（按角色，复用 KPI 数据） ----
const featureCards = computed(function() {
  var kpi = (overview.value && overview.value.kpi) || {}
  var d = overview.value || {}
  if (userStore.isMerchant) {
    return [
      { title: '销售填报', sub: '今日 · ' + (d.salesToday ? '已填报' : '未填报'), num: d.salesToday || '未填', btn: '去填报', grad: 'blue', icon: 'sales', url: '/pagesOperation/sales/index' },
      { title: '账单缴费', sub: '本月待缴', num: d.pendingPayment != null ? d.pendingPayment : '-', btn: '去缴费', grad: 'orange', icon: 'finance', url: '/pagesBusiness/finance/overview' }
    ]
  }
  var roleConfig = {
    property: [
      { title: '工单中心', sub: '待处理工单', num: kpi.pendingWorkOrders != null ? kpi.pendingWorkOrders : '-', btn: '去处理', grad: 'blue', icon: 'workorder', url: '/pages/workorder/list' },
      { title: '今日动态', sub: '今日新建', num: kpi.todayWorkOrders != null ? kpi.todayWorkOrders : '-', btn: '查看', grad: 'cyan', icon: 'list', url: '/pagesWorkorder/workorder/create' }
    ],
    operation: [
      { title: '在营商户', sub: '当前营业', num: kpi.operatingMerchants != null ? kpi.operatingMerchants : '-', btn: '查看', grad: 'blue', icon: 'shop', url: '/pagesOperation/sales/index' },
      { title: '装修筹备', sub: '装修中', num: kpi.renovatingCount != null ? kpi.renovatingCount : '-', btn: '查看', grad: 'cyan', icon: 'renovation', url: '/pagesBusiness/renovation/list' }
    ],
    finance: [
      { title: '本月应收', sub: '应收金额(万)', num: kpi.monthlyReceivable != null ? kpi.monthlyReceivable : '-', btn: '查看', grad: 'blue', icon: 'finance', url: '/pagesBusiness/finance/overview' },
      { title: '逾期金额', sub: '逾期账款(万)', num: kpi.overdueAmount != null ? kpi.overdueAmount : '-', btn: '催缴', grad: 'orange', icon: 'alert-circle', url: '/pagesBusiness/finance/overview' }
    ],
    leasing: [
      { title: '招商意向', sub: '活跃意向', num: kpi.activeIntentions != null ? kpi.activeIntentions : '-', btn: '跟进', grad: 'blue', icon: 'intention', url: '/pagesBusiness/intention/list' },
      { title: '空置铺位', sub: '可招商', num: kpi.vacantShops != null ? kpi.vacantShops : '-', btn: '查看', grad: 'cyan', icon: 'map', url: '/pagesBusiness/contract/list' }
    ]
  }
  return roleConfig[activeRole.value] || roleConfig.property
})

// ---- quick actions (图标网格) ----
const staffQuickActions = [
  { iconName: 'workorderRepair', label: '创建工单', bg: '#FFF1E0', iconColor: '#FA8C16', url: '/pagesWorkorder/workorder/create', perm: 'mobile:workbench:property' },
  { iconName: 'approval', label: '审批任务', bg: '#F3EEFF', iconColor: '#722ED1', url: '/pagesApproval/approval/list' },
  { iconName: 'intention', label: '招商意向', bg: '#FFF1E0', iconColor: '#FA8C16', url: '/pagesBusiness/intention/list', perm: 'mobile:workbench:leasing' },
  { iconName: 'contract', label: '合同管理', bg: '#EAFBEF', iconColor: '#33A45E', url: '/pagesBusiness/contract/list', perm: 'mobile:workbench:leasing' },
  { iconName: 'renovation', label: '开业筹备', bg: '#FFF8E0', iconColor: '#FAAD14', url: '/pagesBusiness/renovation/list', perm: 'mobile:workbench:operation' },
  { iconName: 'finance', label: '收付管理', bg: '#FFEEEE', iconColor: '#F5483B', url: '/pagesBusiness/finance/overview', perm: 'mobile:workbench:finance' },
  { iconName: 'pool', label: '工单池', bg: '#E6FAF9', iconColor: '#13C2C2', url: '/pages/workorder/list', perm: 'mobile:workbench:property' },
  { iconName: 'message', label: '消息中心', bg: '#EBF3FF', iconColor: '#3B6FE0', url: '/pages/message/index' }
]

const merchantQuickActions = [
  { iconName: 'sales', label: '销售填报', bg: '#FFF1E0', iconColor: '#FA8C16', url: '/pagesOperation/sales/index' },
  { iconName: 'finance', label: '账单缴费', bg: '#FFEEEE', iconColor: '#F5483B', url: '/pagesBusiness/finance/overview' },
  { iconName: 'deposit', label: '保证金', bg: '#EAFBEF', iconColor: '#33A45E', url: '/pagesBusiness/deposit/list' },
  { iconName: 'invoice', label: '申请开票', bg: '#F3EEFF', iconColor: '#722ED1', url: '/pagesBusiness/invoice/request' },
  { iconName: 'renovation', label: '装修进度', bg: '#FFF8E0', iconColor: '#FAAD14', url: '/pagesBusiness/renovation/list' },
  { iconName: 'termination', label: '退场进度', bg: '#E6F7FA', iconColor: '#13C2C2', url: '/pagesOperation/termination/list' },
  { iconName: 'contract', label: '我的合同', bg: '#EBF3FF', iconColor: '#3B6FE0', url: '/pagesBusiness/contract/list' },
  { iconName: 'workorderRepair', label: '我要报修', bg: '#FFF1E0', iconColor: '#FA8C16', url: '/pagesWorkorder/workorder/create' }
]

const quickActions = computed(function() {
  if (userStore.isMerchant) return merchantQuickActions
  return staffQuickActions.filter(function(action) {
    if (!action.perm) return true
    return userStore.hasPermission(action.perm)
  })
})

/**
 * 待办业务语义 → Lucide 图标（按标题/类型推断，避免一律三角形告警）
 * @param {object|string} item
 * @returns {string}
 */
function todoIconName(item) {
  if (typeof item === 'string') {
    var byBadge = { danger: 'bell', warning: 'clipboard-check', primary: 'wrench', success: 'calendar-check', info: 'clipboard' }
    return byBadge[item] || 'clipboard'
  }
  var title = String((item && item.title) || '')
  var type = (item && item.type) || ''
  if (/审批|合同/.test(title) || type === 'approval') {
    if (/账单|缴费|物业费|财务/.test(title)) return 'wallet'
    if (/意向|招商/.test(title)) return 'intention'
    return 'clipboard-check'
  }
  if (/装修|筹备|验收|开业/.test(title)) return 'renovation'
  if (/账单|缴费|物业费/.test(title)) return 'wallet'
  if (/巡检/.test(title)) return 'workorderInspect'
  if (/报修|维修|消防|空调|电梯|门禁|照明/.test(title)) return 'workorderRepair'
  if (type === 'overdue') return 'bell'
  if (type === 'task') return 'clipboard'
  return 'clipboard'
}

/**
 * 待办类型 → 图标色
 * @param {string} type
 * @returns {string}
 */
function todoIconColor(type) {
  var map = { danger: '#F5483B', warning: '#FA8C16', primary: '#3B6FE0', success: '#33A45E', info: '#8E8EA0' }
  return map[type] || '#8E8EA0'
}

// 待办图标背景
function todoIconBg(type) {
  var map = { danger: '#FFEEEE', warning: '#FFF1E0', primary: '#EBF3FF', success: '#EAFBEF', info: '#F2F4F8' }
  return map[type] || '#F2F4F8'
}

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

// ---- store data ----
const storeData = computed(() => {
  const d = overview.value
  if (userStore.isMerchant) {
    return {
      occupancy: d.salesToday || '-',
      openCount: d.salesMonth || '-',
      renovatingCount: d.pendingPayment || '-',
      vacantCount: d.pendingTask || '-'
    }
  }
  return {
    occupancy: d.occupancyRate || 78,
    openCount: d.openCount || 156,
    renovatingCount: d.renovatingCount || 12,
    vacantCount: d.vacantCount || 32
  }
})

const storeLabels = computed(() => {
  if (userStore.isMerchant) {
    return { occupancy: '今日销售', openCount: '本月累计', renovatingCount: '待缴费', vacantCount: '待处理' }
  }
  return { occupancy: '出租率', openCount: '营业中', renovatingCount: '装修中', vacantCount: '空置' }
})

// ---- lifecycle ----
onMounted(async () => {
  const windowInfo = uni.getWindowInfo ? uni.getWindowInfo() : uni.getSystemInfoSync()
  statusBarPx.value = windowInfo.statusBarHeight || 0
  appStore.setStatusBarHeight(windowInfo.statusBarHeight || 0)

  if (roles.value.length > 0) {
    activeRole.value = roles.value[0].key
  }

  var cachedOverview = getCache('home_overview')
  var cachedTodos = getCache('home_todos')
  if (cachedOverview) overview.value = cachedOverview
  if (cachedTodos) todoList.value = cachedTodos

  var online = await isOnline()
  if (online) {
    try {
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
      if (!cachedTodos) todoList.value = getStaticTodos()
    }
  } else {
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

let _unreadTimer = null
onShow(async () => {
  if (isFirstLoad.value) {
    isFirstLoad.value = false
  } else {
    await refreshData()
  }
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

async function refreshData() {
  const newRole = userStore.activeIdentity || (userStore.isMerchant ? 'merchant' : 'property')
  const roleChanged = activeRole.value !== newRole

  if (roleChanged) {
    activeRole.value = newRole
    overview.value = {}
    todoList.value = []
    removeCache('home_overview')
    removeCache('home_todos')
  }

  appStore.loadUnreadCount()

  var online = await isOnline()
  if (online) {
    try {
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
  userStore.switchIdentity(role)
  await refreshData()
}

function switchTodoTab(tab) {
  todoTab.value = tab
}

/**
 * 页面跳转（tab / 普通页自动区分）
 * @param {string} url
 */
function navigateTo(url) {
  safeNavigate(url)
}

function goToMessages() {
  safeNavigate('/pages/message/index')
}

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

function resolveMiniLink(link) {
  if (!link) return ''
  var idMatch = link.match(/[?&]id=([^&]+)/)
  var queryId = idMatch ? idMatch[1] : ''
  var taskIdMatch = link.match(/[?&]taskId=([^&]+)/)
  var taskId = taskIdMatch ? taskIdMatch[1] : ''
  var restfulMatch = link.match(/\/(\w+)\/detail\/(\d+)/)
  var restfulId = restfulMatch ? restfulMatch[2] : ''

  if (link.includes('/bill/detail/') && taskId) {
    return '/pagesApproval/approval/detail?id=' + taskId
  }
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
  background: #F4F6FB;
  padding-bottom: 40rpx;
}

/* ========== 渐变头部 ========== */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
  padding: 8rpx 36rpx 116rpx;
  border-radius: 0 0 52rpx 52rpx;
  overflow: hidden;
}
.grad-head--merchant {
  background: linear-gradient(160deg, #34D399 0%, #10B981 60%, #059669 100%);
}

.decor-circle {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}
.decor-circle--1 {
  width: 320rpx; height: 320rpx;
  top: -120rpx; right: -80rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
}
.decor-circle--2 {
  width: 200rpx; height: 200rpx;
  top: 180rpx; left: -60rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.08), transparent 70%);
}

.top-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  position: relative;
  z-index: 3;
}

.head-left {
  flex: 1;
  min-width: 0;
}

.loc {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
  color: rgba(255,255,255,0.92);
  margin-bottom: 12rpx;
}
.loc-text {
  font-size: 24rpx;
  color: rgba(255,255,255,0.92);
}

.greet {
  font-size: 42rpx;
  font-weight: 800;
  color: #fff;
  line-height: 1.2;
}

.greet-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.82);
  margin-top: 10rpx;
}

.bell {
  width: 72rpx; height: 72rpx;
  border-radius: 50%;
  background: rgba(255,255,255,0.22);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34rpx;
  position: relative;
  flex-shrink: 0;
}
.bell-dot {
  position: absolute;
  top: 12rpx; right: 14rpx;
  width: 14rpx; height: 14rpx;
  background: #FF6B6B;
  border-radius: 50%;
  border: 3rpx solid #5B8DEF;
}
.grad-head--merchant .bell-dot {
  border-color: #34D399;
}

/* 商户头部信息 */
.merchant-row {
  display: flex;
  align-items: center;
  gap: 24rpx;
}
.m-avatar {
  width: 100rpx; height: 100rpx;
  border-radius: 30rpx;
  background: rgba(255,255,255,0.28);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 52rpx;
  flex-shrink: 0;
}
.m-detail {
  flex: 1;
  min-width: 0;
}
.m-name {
  font-size: 36rpx;
  font-weight: 800;
  color: #fff;
}
.m-shop {
  font-size: 24rpx;
  color: rgba(255,255,255,0.9);
  margin-top: 6rpx;
}

/* 角色切换 */
.role-scroll {
  position: relative;
  z-index: 3;
  white-space: nowrap;
  margin-top: 28rpx;
}
.role-list {
  display: inline-flex;
  gap: 14rpx;
}
.role-capsule {
  display: inline-flex;
  align-items: center;
  padding: 12rpx 28rpx;
  border-radius: 32rpx;
  background: rgba(255,255,255,0.2);
  flex-shrink: 0;
}
.role-capsule--active {
  background: #fff;
  box-shadow: 0 6rpx 16rpx rgba(0,0,0,0.12);
}
.role-capsule__icon {
  font-size: 26rpx;
  margin-right: 8rpx;
}
.role-capsule__label {
  font-size: 24rpx;
  color: rgba(255,255,255,0.92);
  font-weight: 500;
}
.role-capsule--active .role-capsule__label {
  color: #3B6FE0;
  font-weight: 700;
}

/* 多商户切换 */
.merchant-switch {
  display: inline-flex;
  align-items: center;
  gap: 8rpx;
  margin-top: 24rpx;
  padding: 10rpx 24rpx;
  background: rgba(255,255,255,0.25);
  border-radius: 32rpx;
  font-size: 24rpx;
  color: #fff;
  position: relative;
  z-index: 3;
}
.merchant-switch-arrow {
  font-size: 28rpx;
}

/* ========== 双色大功能卡 ========== */
.feat-row {
  display: flex;
  gap: 24rpx;
  padding: 0 28rpx;
  margin-top: -76rpx;
  position: relative;
  z-index: 5;
}
.feat {
  flex: 1;
  border-radius: 36rpx;
  padding: 32rpx 28rpx;
  color: #fff;
  position: relative;
  overflow: hidden;
  min-height: 210rpx;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}
.feat--blue {
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  box-shadow: 0 16rpx 40rpx rgba(59,111,224,0.28);
}
.feat--cyan {
  background: linear-gradient(135deg, #36CFC9, #13C2C2);
  box-shadow: 0 16rpx 40rpx rgba(19,194,194,0.25);
}
.feat--orange {
  background: linear-gradient(135deg, #34D399, #10B981);
  box-shadow: 0 16rpx 40rpx rgba(16,185,129,0.28);
}
.feat-top {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: flex-start;
  gap: 16rpx;
}
.feat-icon-wrap {
  width: 84rpx;
  height: 84rpx;
  border-radius: 22rpx;
  background: rgba(255, 255, 255, 0.22);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.feat-text {
  flex: 1;
  min-width: 0;
}
.feat-title {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
}
.feat-sub {
  display: block;
  font-size: 22rpx;
  opacity: 0.9;
  margin-top: 6rpx;
}
.feat-bottom {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  position: relative;
  z-index: 2;
}
.feat-num {
  font-size: 52rpx;
  font-weight: 800;
  line-height: 1;
}
.feat-btn {
  display: inline-flex;
  align-items: center;
  gap: 4rpx;
  background: rgba(255,255,255,0.28);
  padding: 8rpx 24rpx;
  border-radius: 28rpx;
  font-size: 24rpx;
  font-weight: 600;
}
.feat-bg {
  position: absolute;
  right: 8rpx;
  bottom: 8rpx;
  opacity: 1;
  pointer-events: none;
}

/* ========== 商户合同状态卡 ========== */
.contract-card {
  margin: 28rpx 28rpx 0;
  background: #fff;
  border-radius: 36rpx;
  padding: 32rpx;
  box-shadow: 0 16rpx 40rpx rgba(5,150,105,0.16);
}
.contract-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.contract-label {
  display: block;
  font-size: 24rpx;
  color: #9AA3B2;
}
.contract-no {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
  color: #1A1F36;
  margin-top: 6rpx;
}
.contract-right {
  text-align: right;
}
.contract-rent {
  display: block;
  font-size: 36rpx;
  font-weight: 800;
  color: #059669;
  margin-top: 6rpx;
}
.contract-stats {
  display: flex;
  align-items: center;
  margin-top: 24rpx;
  padding-top: 24rpx;
  border-top: 1rpx solid #F2F4F8;
}
.cstat {
  flex: 1;
  text-align: center;
}
.cstat-num {
  display: block;
  font-size: 34rpx;
  font-weight: 800;
}
.cstat-blue { color: #3B6FE0; }
.cstat-green { color: #33A45E; }
.cstat-orange { color: #FA8C16; }
.cstat-lab {
  display: block;
  font-size: 22rpx;
  color: #9AA3B2;
  margin-top: 6rpx;
}
.cstat-div {
  width: 1rpx;
  height: 56rpx;
  background: #F2F4F8;
}

/* ========== 单色线性图标网格 ========== */
.grid-card {
  background: #fff;
  border-radius: 36rpx;
  margin: 28rpx;
  padding: 32rpx 16rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 28rpx 8rpx;
}
.gcell {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14rpx;
}
.gicon {
  width: 112rpx;
  height: 112rpx;
  border-radius: 30rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.glabel {
  font-size: 24rpx;
  color: #5A6273;
  font-weight: 500;
}

/* ========== 概况 Banner ========== */
.banner {
  margin: 0 28rpx;
  border-radius: 36rpx;
  padding: 32rpx 36rpx;
  color: #fff;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(120deg, #5B8DEF, #36CFC9);
  box-shadow: 0 12rpx 32rpx rgba(59,111,224,0.18);
}
.banner--orange {
  background: linear-gradient(120deg, #34D399, #10B981);
  box-shadow: 0 12rpx 32rpx rgba(16,185,129,0.18);
}
.banner-main {
  position: relative;
  z-index: 2;
  flex: 1;
}
.banner-title {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
}
.banner-desc {
  display: block;
  font-size: 24rpx;
  opacity: 0.92;
  margin-top: 8rpx;
}
.banner-stats {
  display: flex;
  gap: 32rpx;
  margin-top: 20rpx;
}
.bstat-num {
  display: block;
  font-size: 36rpx;
  font-weight: 800;
}
.bstat-lab {
  display: block;
  font-size: 22rpx;
  opacity: 0.85;
  margin-top: 2rpx;
}
.banner-emoji {
  font-size: 96rpx;
  opacity: 0.5;
  flex-shrink: 0;
}

/* ========== 待办列表 ========== */
.sec {
  margin: 36rpx 28rpx 0;
}
.sec-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
}
.sec-title-wrap {
  display: flex;
  align-items: center;
}
.sec-bar {
  width: 8rpx; height: 30rpx;
  background: #3B6FE0;
  border-radius: 6rpx;
  margin-right: 14rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #1A1F36;
}
.sec-more {
  display: inline-flex;
  align-items: center;
  gap: 4rpx;
  font-size: 24rpx;
  color: #9AA3B2;
}

.todo-tabs {
  white-space: nowrap;
  margin-bottom: 20rpx;
}
.todo-tabs-inner {
  display: inline-flex;
  gap: 16rpx;
}
.todo-tab {
  display: inline-flex;
  align-items: center;
  padding: 10rpx 28rpx;
  border-radius: 32rpx;
  background: #fff;
  flex-shrink: 0;
  box-shadow: 0 4rpx 12rpx rgba(28,34,48,0.04);
}
.todo-tab--active {
  background: #3B6FE0;
}
.todo-tab__text {
  font-size: 26rpx;
  color: #6E7585;
}
.todo-tab--active .todo-tab__text {
  color: #fff;
  font-weight: 600;
}
.todo-tab__badge {
  min-width: 32rpx; height: 32rpx;
  border-radius: 16rpx;
  background: #FFEEEE;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-left: 10rpx;
  padding: 0 8rpx;
}
.todo-tab--active .todo-tab__badge {
  background: rgba(255,255,255,0.3);
}
.todo-tab__badge-text {
  font-size: 20rpx;
  color: #F5483B;
  line-height: 1;
}
.todo-tab--active .todo-tab__badge-text {
  color: #fff;
}

.todo {
  background: #fff;
  border-radius: 32rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
  overflow: hidden;
}
.titem {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: 26rpx 28rpx;
  border-bottom: 1rpx solid #F2F4F8;
}
.titem:last-child {
  border-bottom: none;
}
.tici {
  width: 76rpx; height: 76rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.tici-emoji {
  font-size: 36rpx;
}
.ttxt {
  flex: 1;
  min-width: 0;
}
.ttitle {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tsub {
  display: block;
  font-size: 24rpx;
  color: #9AA3B2;
  margin-top: 4rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tbadge {
  padding: 6rpx 18rpx;
  border-radius: 20rpx;
  flex-shrink: 0;
}
.tbadge-text {
  font-size: 22rpx;
  font-weight: 600;
}
.tbadge--danger { background: #FFEEEE; }
.tbadge--danger .tbadge-text { color: #F5483B; }
.tbadge--warning { background: #FFF1E0; }
.tbadge--warning .tbadge-text { color: #FA8C16; }
.tbadge--primary { background: #EBF3FF; }
.tbadge--primary .tbadge-text { color: #3B6FE0; }
.tbadge--success { background: #EAFBEF; }
.tbadge--success .tbadge-text { color: #33A45E; }
.tbadge--info { background: #F2F4F8; }
.tbadge--info .tbadge-text { color: #6E7585; }

.todo-empty {
  text-align: center;
  padding: 64rpx 0;
}
.todo-empty__text {
  font-size: 26rpx;
  color: #9AA3B2;
}

.bottom-spacer {
  height: 60rpx;
}
</style>
