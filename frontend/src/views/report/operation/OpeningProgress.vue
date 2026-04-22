<template>
  <div class="opening-progress-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI 卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.openingProgress.totalCount') }}</div>
          <div class="kpi-value">{{ reportData.totalCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.openingProgress.renovatingCount') }}</div>
          <div class="kpi-value warning">{{ reportData.renovatingCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.openingProgress.pendingAcceptanceCount') }}</div>
          <div class="kpi-value primary">{{ reportData.pendingAcceptanceCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.openingProgress.pendingOpeningCount') }}</div>
          <div class="kpi-value success">{{ reportData.pendingOpeningCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.openingProgress.openedCount') }}</div>
          <div class="kpi-value">{{ reportData.openedCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.openingProgress.openingRate') }}</div>
          <div class="kpi-value primary">{{ formatPercent(reportData.openingRate) }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表 + 表格 -->
    <el-row :gutter="16" class="content-row">
      <!-- 状态分布饼图 -->
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.openingProgress.statusDistribution') }}</div>
          <div ref="pieChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- 明细表格 -->
      <el-col :xs="24" :lg="16">
        <div class="table-card">
          <div class="section-title">{{ t('report.openingProgress.title') }}</div>
          <el-table :data="reportData.details" size="small" stripe max-height="420">
            <el-table-column prop="shopName" :label="t('report.openingProgress.colShopName')" min-width="120" show-overflow-tooltip />
            <el-table-column prop="merchantName" :label="t('report.openingProgress.colMerchant')" min-width="100" show-overflow-tooltip />
            <el-table-column prop="brandName" :label="t('report.openingProgress.colBrand')" min-width="100" show-overflow-tooltip />
            <el-table-column prop="renovationType" :label="t('report.openingProgress.colRenovationType')" width="90" align="center">
              <template #default="{ row }">{{ formatRenovationType(row.renovationType) }}</template>
            </el-table-column>
            <el-table-column prop="plannedEndDate" :label="t('report.openingProgress.colPlannedEnd')" width="100" align="center" />
            <el-table-column prop="actualEndDate" :label="t('report.openingProgress.colActualEnd')" width="100" align="center" />
            <el-table-column prop="openingDate" :label="t('report.openingProgress.colOpeningDate')" width="100" align="center" />
            <el-table-column prop="scheduleDeviation" :label="t('report.openingProgress.colDeviation')" width="90" align="center">
              <template #default="{ row }">
                <span v-if="row.scheduleDeviation != null" :class="getDeviationClass(row.scheduleDeviation)">
                  {{ row.scheduleDeviation > 0 ? '+' : '' }}{{ row.scheduleDeviation }}
                </span>
                <span v-else>--</span>
              </template>
            </el-table-column>
            <el-table-column prop="statusName" :label="t('report.openingProgress.colStatus')" width="100" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.status === 'RENOVATING'" type="warning" size="small">{{ t('report.openingProgress.statusRenovating') }}</el-tag>
                <el-tag v-else-if="row.status === 'PENDING_ACCEPTANCE'" type="primary" size="small">{{ t('report.openingProgress.statusPendingAcceptance') }}</el-tag>
                <el-tag v-else-if="row.status === 'PENDING_OPENING'" type="success" size="small">{{ t('report.openingProgress.statusPendingOpening') }}</el-tag>
                <el-tag v-else-if="row.status === 'OPENED'" type="info" size="small">{{ t('report.openingProgress.statusOpened') }}</el-tag>
                <el-tag v-else size="small">{{ row.statusName || '--' }}</el-tag>
              </template>
            </el-table-column>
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
import { getOpeningProgress } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  totalCount: 0,
  renovatingCount: 0,
  pendingAcceptanceCount: 0,
  pendingOpeningCount: 0,
  openedCount: 0,
  openingRate: null,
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

function formatRenovationType(type) {
  if (!type) return '--'
  const map = { 'STANDARD': '标准装修', 'SIMPLE': '简易装修', 'MAJOR': '大型装修' }
  return map[type] || type
}

function getDeviationClass(dev) {
  if (dev > 5) return 'deviation-danger'
  if (dev > 0) return 'deviation-warning'
  if (dev < 0) return 'deviation-success'
  return ''
}

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getOpeningProgress(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initPieChart()
    }
  } catch (e) {
    console.error('获取开业筹备进度数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function handleExport() {
  // 使用 el-table 内置导出
  console.log('Export not implemented for opening progress')
}

function initPieChart() {
  if (!pieChartRef.value) return
  if (pieChartRef.value.clientWidth === 0) { setTimeout(() => initPieChart(), 100); return }
  if (pieChart) pieChart.dispose()
  pieChart = echarts.init(pieChartRef.value)

  const dist = reportData.value.statusDistribution || []
  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  const statusNameMap = {
    'RENOVATING': t('report.openingProgress.statusRenovating'),
    'PENDING_ACCEPTANCE': t('report.openingProgress.statusPendingAcceptance'),
    'PENDING_OPENING': t('report.openingProgress.statusPendingOpening'),
    'OPENED': t('report.openingProgress.statusOpened'),
    'COMPLETED': t('report.openingProgress.statusCompleted')
  }

  const data = dist.map(item => ({
    name: statusNameMap[item.status] || item.status || '未知',
    value: item.count || 0
  }))

  const colors = ['#F59E0B', '#3B82F6', '#10B981', '#6B7280', '#8B5CF6']

  pieChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)',
      backgroundColor: bgColor,
      borderColor: bgColor
    },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center',
      textStyle: { color: textColor, fontSize: 11 },
      itemWidth: 12,
      itemHeight: 12
    },
    color: colors,
    series: [{
      name: t('report.openingProgress.statusDistribution'),
      type: 'pie',
      radius: ['45%', '75%'],
      center: ['35%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 2 },
      label: { show: false },
      emphasis: {
        label: { show: true, fontWeight: 'bold', fontSize: 13 }
      },
      data
    }]
  })
}

function handleResize() {
  pieChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  pieChart?.dispose()
})
</script>

<style lang="scss" scoped>
.opening-progress-page { padding: 16px; }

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

.deviation-danger { color: var(--danger); font-weight: 600; }
.deviation-warning { color: var(--warning); font-weight: 600; }
.deviation-success { color: var(--success); font-weight: 600; }
</style>
