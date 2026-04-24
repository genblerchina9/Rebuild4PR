<template>
  <div class="page-container">
    <!-- 顶部欢迎栏 -->
    <div class="workbench-header">
      <div class="header-left">
        <h2 class="greeting">{{ greeting }}，{{ userStore.displayName || userStore.username }}</h2>
        <p class="sub-text">{{ t('dashboard.title') }} · {{ todayText }}</p>
      </div>
      <div class="header-right">
        <el-button :icon="RefreshCw" :loading="dashboardStore.refreshing" circle
                   :title="t('dashboard.refresh')" @click="handleRefresh" />
      </div>
    </div>

    <!-- KPI 卡片区 -->
    <div class="kpi-section">
      <div v-for="(kpi, index) in currentKpiConfig" :key="kpi.field"
           class="kpi-card" :style="{ '--delay': index * 0.08 + 's' }">
        <div class="kpi-icon" :style="{ backgroundColor: kpi.color + '18', color: kpi.color }">
          <component :is="kpi.icon" :size="22" />
        </div>
        <div class="kpi-body">
          <span class="kpi-value">{{ formatKpiValue(kpiData[kpi.field], kpi.unit) }}</span>
          <span class="kpi-label">{{ t(kpi.label) }}</span>
        </div>
      </div>
    </div>

    <!-- 主内容区：待办 + 侧边栏 -->
    <div class="main-content">
      <!-- 左侧：待办事项（核心区域） -->
      <div class="todo-section">
        <div class="section-header">
          <h3><ClipboardList :size="18" /> {{ t('dashboard.todo.title') }}</h3>
          <div class="todo-tabs">
            <span v-for="cat in todoCategories" :key="cat.key"
                  :class="['tab-item', { active: currentCategory === cat.key, overdue: cat.key === 'overdue' }]"
                  @click="switchCategory(cat.key)">
              {{ t(cat.label) }}
              <em v-if="todoCounts[cat.key] > 0" :class="{ 'count-overdue': cat.key === 'overdue' }">
                {{ todoCounts[cat.key] }}
              </em>
            </span>
          </div>
        </div>

        <div v-loading="dashboardStore.todoLoading" class="todo-list">
          <div v-if="todoList.length === 0" class="todo-empty">
            <CheckCircle :size="40" style="color: var(--text-placeholder);" />
            <p>{{ t('dashboard.todo.empty') }}</p>
          </div>

          <div v-for="item in todoList" :key="item.id"
               :class="['todo-item', { 'is-overdue': item.isOverdue }]"
               @click="handleTodoClick(item)">
            <div class="todo-indicator" :style="{ backgroundColor: getCategoryColor(item.category) }" />
            <div class="todo-body">
              <div class="todo-title">{{ item.title }}</div>
              <div class="todo-desc">{{ item.description }}</div>
            </div>
            <div class="todo-meta">
              <span v-if="item.isOverdue" class="overdue-badge">
                <AlertCircle :size="12" />
                {{ t('dashboard.todo.overdueDays', { days: item.overdueDays }) }}
              </span>
              <span v-else-if="item.dueDate" class="due-date">
                <Clock :size="12" /> {{ item.dueDate }}
              </span>
              <ChevronRight :size="16" class="arrow-icon" />
            </div>
          </div>
        </div>

        <!-- 待办分页 -->
        <div v-if="todoList.length > 0" class="todo-pagination">
          <el-pagination
            v-model:current-page="dashboardStore.todoPage"
            :page-size="dashboardStore.todoSize"
            :total="todoCounts.total"
            layout="prev, pager, next"
            size="small"
            @current-change="handlePageChange"
          />
        </div>
      </div>

      <!-- 右侧边栏 -->
      <div class="side-section">
        <!-- 快捷入口 -->
        <div class="quick-actions-card">
          <h4>{{ t('dashboard.quick.title') }}</h4>
          <div class="quick-grid">
            <div v-for="action in currentQuickActions" :key="action.route"
                 class="quick-item" @click="$router.push(action.route)">
              <div class="quick-icon">
                <component :is="action.icon" :size="20" />
              </div>
              <span>{{ t(action.label) }}</span>
            </div>
          </div>
        </div>

        <!-- 图表 -->
        <div class="chart-card">
          <h4>{{ t('dashboard.chart.shopOverview') }}</h4>
          <div ref="chartRef" class="chart-container" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useDashboardStore } from '@/stores/dashboard'
import { ROLE_KPI_CONFIG, TODO_CATEGORIES, ROLE_QUICK_ACTIONS } from '@/config/workbenchConfig'
import { RefreshCw } from 'lucide-vue-next'
import * as echarts from 'echarts'

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()
const dashboardStore = useDashboardStore()

const chartRef = ref(null)
let chartInstance = null

// 当前待办分类
const currentCategory = ref('all')

// ========= 计算属性 =========

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const todayText = computed(() => {
  const d = new Date()
  const weekDays = ['日', '一', '二', '三', '四', '五', '六']
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 星期${weekDays[d.getDay()]}`
})

const currentKpiConfig = computed(() => {
  return ROLE_KPI_CONFIG[dashboardStore.role] || ROLE_KPI_CONFIG.employee
})

const kpiData = computed(() => dashboardStore.kpiData)
const todoList = computed(() => dashboardStore.todoList)
const todoCounts = computed(() => dashboardStore.todoCounts)
const todoCategories = computed(() => TODO_CATEGORIES)

const currentQuickActions = computed(() => {
  return ROLE_QUICK_ACTIONS[dashboardStore.role] || ROLE_QUICK_ACTIONS.employee
})

// ========= 方法 =========

function formatKpiValue(val, unit) {
  if (val == null) return '--'
  if (unit === '%') return `${val}%`
  if (unit === 'dashboard.kpi.unitYuan') {
    return typeof val === 'number' ? `¥${val.toLocaleString()}` : `¥${val}`
  }
  return String(val)
}

function getCategoryColor(category) {
  const cat = TODO_CATEGORIES.find(c => c.key === category)
  return cat?.color || '#909399'
}

function switchCategory(category) {
  currentCategory.value = category
  dashboardStore.loadTodos(category, 1)
}

function handlePageChange(page) {
  dashboardStore.loadTodos(undefined, page)
}

function handleTodoClick(item) {
  if (!item.link) return
  const resolved = router.resolve(item.link)
  if (resolved.matched.length > 0) {
    router.push(item.link)
  } else {
    ElMessage.warning('当前角色无该页面访问权限，请联系管理员分配菜单权限')
  }
}

async function handleRefresh() {
  await dashboardStore.refreshAll()
  renderChart()
}

// ========= 图表 =========

function renderChart() {
  if (!chartRef.value) return
  const chartData = dashboardStore.chartData?.shopOverview
  if (!chartData) return
  if (chartRef.value.clientWidth === 0 || chartRef.value.clientHeight === 0) {
    setTimeout(() => renderChart(), 100)
    return
  }

  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }

  const isDark = document.documentElement.classList.contains('dark')
  const labelColor = isDark ? '#CBD5E1' : '#606266'
  const borderColor = isDark ? '#1E3048' : '#fff'

  const option = {
    tooltip: { trigger: 'item', formatter: '{b}: {c}' },
    color: ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C'],
    series: [{
      type: 'pie',
      radius: ['45%', '70%'],
      center: ['50%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 4, borderColor, borderWidth: 2 },
      label: { show: true, fontSize: 11, color: labelColor },
      data: [
        { value: chartData.vacant || 0, name: t('dashboard.kpi.vacantShops') },
        { value: chartData.operating || 0, name: t('dashboard.kpi.operatingMerchants') },
        { value: chartData.renovating || 0, name: t('dashboard.kpi.renovatingCount') },
        { value: Math.max(0, (chartData.total || 0) - (chartData.vacant || 0) - (chartData.operating || 0) - (chartData.renovating || 0)), name: '其他' }
      ].filter(d => d.value > 0)
    }]
  }
  chartInstance.setOption(option, true)
}

// ========= 生命周期 =========

onMounted(async () => {
  await dashboardStore.init()
  nextTick(() => renderChart())
})

// 图表数据变化时重绘
watch(() => dashboardStore.chartData, () => {
  nextTick(() => renderChart())
}, { deep: true })

// 窗口resize处理
window.addEventListener('resize', () => {
  chartInstance?.resize()
})
</script>

<style lang="scss" scoped>
.page-container {
  padding: 16px;
  background: var(--bg-section);
  min-height: calc(100vh - 60px);
  overflow: hidden;
  max-width: 100%;
}

/* ====== 顶部 ====== */
.workbench-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;

  .greeting {
    font-size: 20px;
    font-weight: 600;
    color: var(--text-primary);
    margin: 0 0 4px;
  }

  .sub-text {
    font-size: 13px;
    color: var(--text-secondary);
    margin: 0;
  }
}

/* ====== KPI 卡片 ====== */
.kpi-section {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 12px;
  overflow: hidden;
}

.kpi-card {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 18px 20px;
  display: flex;
  align-items: center;
  gap: 14px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  transition: transform 0.2s, box-shadow 0.2s;
  animation: fadeInUp 0.4s ease forwards;
  animation-delay: var(--delay);
  opacity: 0;
  overflow: hidden;
  min-width: 0;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  }

  .kpi-icon {
    width: 44px;
    height: 44px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .kpi-body {
    display: flex;
    flex-direction: column;

    .kpi-value {
      font-size: 22px;
      font-weight: 700;
      color: var(--text-primary);
      line-height: 1.2;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .kpi-label {
      font-size: 12px;
      color: var(--text-secondary);
      margin-top: 4px;
    }
  }
}

/* ====== 主内容区 ====== */
.main-content {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 12px;
}

/* ====== 待办区域 ====== */
.todo-section {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);

  .section-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;

    h3 {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  .todo-tabs {
    display: flex;
    gap: 4px;

    .tab-item {
      padding: 4px 12px;
      font-size: 13px;
      color: var(--text-secondary);
      border-radius: 4px;
      cursor: pointer;
      transition: all 0.2s;
      user-select: none;

      &:hover {
        color: var(--primary);
        background: var(--bg-info-light);
      }

      &.active {
        color: var(--primary);
        background: var(--bg-info-light);
        font-weight: 500;
      }

      &.overdue.active {
        color: var(--danger);
        background: var(--bg-danger-light);
      }

      em {
        font-style: normal;
        font-size: 11px;
        background: var(--border-base);
        color: var(--text-regular);
        padding: 1px 5px;
        border-radius: 8px;
        margin-left: 4px;

        &.count-overdue {
          background: var(--danger);
          color: var(--text-inverse);
        }
      }
    }
  }
}

.todo-list {
  min-height: 120px;
  max-height: 440px;
  overflow-y: auto;
}

.todo-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 0;
  color: var(--text-placeholder);

  p {
    margin-top: 12px;
    font-size: 14px;
  }
}

.todo-item {
  display: flex;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid var(--border-lighter);
  cursor: pointer;
  transition: background 0.15s;
  border-radius: 4px;

  &:hover {
    background: var(--bg-page);
  }

  &:last-child {
    border-bottom: none;
  }

  &.is-overdue {
    .todo-title {
      color: var(--danger);
    }
  }

  .todo-indicator {
    width: 4px;
    height: 32px;
    border-radius: 2px;
    margin-right: 12px;
    flex-shrink: 0;
  }

  .todo-body {
    flex: 1;
    min-width: 0;

    .todo-title {
      font-size: 14px;
      font-weight: 500;
      color: var(--text-primary);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .todo-desc {
      font-size: 12px;
      color: var(--text-secondary);
      margin-top: 2px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }

  .todo-meta {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
    margin-left: 12px;

    .overdue-badge {
      display: flex;
      align-items: center;
      gap: 3px;
      font-size: 12px;
      color: var(--danger);
      background: var(--bg-danger-light);
      padding: 2px 8px;
      border-radius: 4px;
      font-weight: 500;
    }

    .due-date {
      display: flex;
      align-items: center;
      gap: 3px;
      font-size: 12px;
      color: var(--text-secondary);
    }

    .arrow-icon {
      color: var(--text-placeholder);
    }
  }
}

.todo-pagination {
  display: flex;
  justify-content: center;
  padding-top: 12px;
}

/* ====== 右侧边栏 ====== */
.side-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.quick-actions-card {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 18px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);

  h4 {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin: 0 0 14px;
  }

  .quick-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 10px;
  }

  .quick-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 12px;
    border-radius: 6px;
    cursor: pointer;
    transition: all 0.2s;
    background: var(--bg-page);

    &:hover {
      background: var(--bg-info-light);
      color: var(--primary);
    }

    .quick-icon {
      width: 32px;
      height: 32px;
      border-radius: 6px;
      background: var(--bg-card);
      display: flex;
      align-items: center;
      justify-content: center;
      color: var(--text-regular);
      flex-shrink: 0;
    }

    span {
      font-size: 12px;
      color: var(--text-regular);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    &:hover .quick-icon {
      color: var(--primary);
    }

    &:hover span {
      color: var(--primary);
    }
  }
}

.chart-card {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 18px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);

  h4 {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin: 0 0 14px;
  }

  .chart-container {
    height: 240px;
  }
}

/* ====== 动画 ====== */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* ====== 响应式 ====== */
@media (max-width: 1200px) {
  .kpi-section {
    grid-template-columns: repeat(2, 1fr);
  }

  .main-content {
    grid-template-columns: 1fr;
  }

  .side-section {
    flex-direction: row;

    .quick-actions-card,
    .chart-card {
      flex: 1;
    }
  }
}

@media (max-width: 768px) {
  .page-container {
    padding: 0;
  }

  .kpi-section {
    grid-template-columns: 1fr 1fr;
  }

  .side-section {
    flex-direction: column;
  }

  .todo-section .section-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
}
</style>
