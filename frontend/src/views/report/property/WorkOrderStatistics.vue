<template>
  <div class="work-order-statistics-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      date-type="daterange"
      date-label="创建日期"
      @search="handleSearch"
    />

    <!-- KPI 卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.totalCount') }}</div>
          <div class="kpi-value">{{ reportData.totalCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.pendingCount') }}</div>
          <div class="kpi-value warning">{{ (reportData.pendingCount ?? 0) + (reportData.assignedCount ?? 0) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.inProgressCount') }}</div>
          <div class="kpi-value primary">{{ reportData.inProgressCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.completedCount') }}</div>
          <div class="kpi-value success">{{ reportData.completedCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.avgHandlingHours') }}</div>
          <div class="kpi-value">{{ formatNum(reportData.avgHandlingHours) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.onTimeRate') }}</div>
          <div class="kpi-value success">{{ formatPercent(reportData.onTimeRate) }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表 + 表格 -->
    <el-row :gutter="16" class="content-row">
      <!-- 状态分布饼图 -->
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.workOrder.byStatus') }}</div>
          <div ref="pieChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- 明细表格 -->
      <el-col :xs="24" :lg="16">
        <div class="table-card">
          <div class="section-title">{{ t('report.workOrder.title') }}</div>
          <el-table :data="reportData.details" size="small" stripe max-height="420">
            <el-table-column prop="orderNo" :label="t('report.workOrder.orderNo')" min-width="160" show-overflow-tooltip />
            <el-table-column prop="orderTypeName" :label="t('report.workOrder.orderType')" min-width="100" align="center" />
            <el-table-column prop="priorityName" :label="t('report.workOrder.priority')" min-width="80" align="center">
              <template #default="{ row }">
                <span v-if="row.priorityName === '紧急' || row.priorityName === 'Urgent'" class="priority-urgent">{{ t('report.workOrder.priorityUrgent') }}</span>
                <span v-else-if="row.priorityName === '高' || row.priorityName === 'High'" class="priority-high">{{ t('report.workOrder.priorityHigh') }}</span>
                <span v-else>{{ row.priorityName || '--' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="statusName" :label="t('report.workOrder.colStatus')" min-width="90" align="center">
              <template #default="{ row }">{{ row.statusName || '--' }}</template>
            </el-table-column>
            <el-table-column prop="buildingName" :label="t('report.workOrder.colBuilding')" min-width="100" show-overflow-tooltip />
            <el-table-column prop="shopName" :label="t('report.workOrder.shopName')" min-width="120" show-overflow-tooltip />
            <el-table-column prop="createTime" :label="t('report.workOrder.createTime')" min-width="150" />
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getWorkOrderStatistics } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  totalCount: 0,
  pendingCount: 0,
  assignedCount: 0,
  inProgressCount: 0,
  completedCount: 0,
  closedCount: 0,
  cancelledCount: 0,
  avgHandlingHours: null,
  onTimeRate: null,
  statusDistribution: [],
  details: []
})

const pieChartRef = ref(null)
const filterRef = ref(null)
let pieChart = null

function formatPercent(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1) + '%'
}

function formatNum(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1)
}

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getWorkOrderStatistics(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initPieChart()
    }
  } catch (e) {
    console.error('获取工单统计数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function initPieChart() {
  if (!pieChartRef.value) return
  if (pieChartRef.value.clientWidth === 0) { setTimeout(() => initPieChart(), 100); return }
  if (!pieChart) {
    pieChart = echarts.init(pieChartRef.value)
  }

  const dist = reportData.value.statusDistribution || []
  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'
  const statusColors = isDark
    ? ['#F59E0B', '#60A5FA', '#A78BFA', '#34D399', '#9CA3AF', '#F87171']
    : ['#F59E0B', '#3B82F6', '#6366F1', '#10B981', '#6B7280', '#EF4444']

  const statusNameMap = {
    'PENDING': t('report.workOrder.statusPending'),
    'ASSIGNED': t('report.workOrder.statusAssigned'),
    'IN_PROGRESS': t('report.workOrder.statusInProgress'),
    'COMPLETED': t('report.workOrder.statusCompleted'),
    'CLOSED': t('report.workOrder.statusClosed'),
    'CANCELLED': t('report.workOrder.statusCancelled'),
  }

  const data = dist.map(item => ({
    name: statusNameMap[item.status] || item.status || '未知',
    value: item.count || 0
  }))

  pieChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)', backgroundColor: bgColor, borderColor: bgColor, textStyle: { color: textColor } },
    legend: { orient: 'vertical', right: 10, top: 'center', textStyle: { color: textColor, fontSize: 11 }, itemWidth: 12, itemHeight: 12 },
    color: statusColors,
    series: [{
      name: t('report.workOrder.byStatus'),
      type: 'pie',
      radius: ['45%', '75%'],
      center: ['35%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 2 },
      label: { show: false },
      emphasis: { label: { show: true, fontWeight: 'bold', fontSize: 13, color: textColor } },
      data
    }]
  })
}

function handleResize() {
  pieChart?.resize()
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  fetchData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  pieChart?.dispose()
})
</script>

<style lang="scss" scoped>
.work-order-statistics-page { padding: 16px; }

.kpi-row { margin-bottom: 16px; }

.kpi-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  text-align: center;
  box-shadow: var(--shadow-sm);

  .kpi-label { font-size: 12px; color: var(--text-secondary); margin-bottom: 8px; }
  .kpi-value { font-size: 26px; font-weight: 700; color: var(--text-primary); }
  .kpi-value.primary { color: var(--primary); }
  .kpi-value.success { color: var(--success); }
  .kpi-value.warning { color: var(--warning); }
}

.content-row { margin-bottom: 16px; }

.chart-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);
  height: 460px;

  .chart-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
  .chart-canvas { height: calc(100% - 30px); min-height: 380px; }
}

.table-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);
  height: 460px;

  .section-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
}

.priority-urgent { color: var(--danger); font-weight: 600; }
.priority-high { color: var(--warning); font-weight: 600; }
</style>
