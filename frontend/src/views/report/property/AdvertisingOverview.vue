<template>
  <div class="advertising-overview-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
    />

    <!-- KPI 卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.advertising.totalCount') }}</div>
          <div class="kpi-value">{{ reportData.totalCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.advertising.availableCount') }}</div>
          <div class="kpi-value success">{{ reportData.availableCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.advertising.rentedCount') }}</div>
          <div class="kpi-value primary">{{ reportData.rentedCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.advertising.totalArea') }}</div>
          <div class="kpi-value">{{ formatArea(reportData.totalArea) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.advertising.totalMonthlyRent') }}</div>
          <div class="kpi-value">{{ formatMoney(reportData.totalMonthlyRent) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.advertising.rentedRate') }}</div>
          <div class="kpi-value primary">{{ formatPercent(reportData.rentedRate) }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.advertising.statusDistribution') }}</div>
          <div ref="statusChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="kpi-detail-card">
          <div class="detail-row">
            <span class="detail-label">{{ t('report.advertising.maintenanceCount') }}</span>
            <span class="detail-value warning">{{ reportData.maintenanceCount ?? '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">{{ t('report.advertising.reservedCount') }}</span>
            <span class="detail-value">{{ reportData.reservedCount ?? '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">{{ t('report.advertising.availableRate') }}</span>
            <span class="detail-value success">{{ formatPercent(reportData.availableRate) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">{{ t('report.advertising.avgMonthlyRentPerArea') }}</span>
            <span class="detail-value">{{ formatMoney(reportData.avgMonthlyRentPerArea) }}</span>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getAdvertisingOverview } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  totalCount: 0,
  availableCount: 0,
  rentedCount: 0,
  maintenanceCount: 0,
  reservedCount: 0,
  totalArea: null,
  availableArea: null,
  totalMonthlyRent: null,
  avgMonthlyRentPerArea: null,
  availableRate: null,
  rentedRate: null,
  statusDistribution: []
})

const statusChartRef = ref(null)
const filterRef = ref(null)
let statusChart = null

function formatPercent(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1) + '%'
}

function formatArea(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1) + ' m²'
}

function formatMoney(val) {
  if (val == null) return '--'
  return '¥' + Number(val).toFixed(2)
}

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getAdvertisingOverview(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initStatusChart()
    }
  } catch (e) {
    console.error('获取广告位概览数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function initStatusChart() {
  if (!statusChartRef.value) return
  if (statusChartRef.value.clientWidth === 0) { setTimeout(() => initStatusChart(), 100); return }
  if (!statusChart) {
    statusChart = echarts.init(statusChartRef.value)
  }

  const dist = reportData.value.statusDistribution || []
  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  const statusNameMap = {
    'AVAILABLE': t('report.advertising.statusAvailable'),
    'RENTED': t('report.advertising.statusRented'),
    'MAINTENANCE': t('report.advertising.statusMaintenance'),
    'RESERVED': t('report.advertising.statusReserved'),
  }

  const colors = ['#10B981', '#3B82F6', '#F59E0B', '#8B5CF6']

  const data = dist.map(item => ({
    name: statusNameMap[item.status] || item.status || '未知',
    value: item.count || 0,
    area: item.area
  }))

  statusChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        const item = dist[params.dataIndex] || {}
        return `${params.name}<br/>${t('report.advertising.colRank')}: ${params.value}<br/>${t('report.advertising.colArea')}: ${Number(item.area || 0).toFixed(1)} m²`
      },
      backgroundColor: bgColor,
      borderColor: bgColor,
      textStyle: { color: textColor }
    },
    legend: { orient: 'vertical', right: 10, top: 'center', textStyle: { color: textColor, fontSize: 11 }, itemWidth: 12, itemHeight: 12 },
    color: colors,
    series: [{
      name: t('report.advertising.statusDistribution'),
      type: 'pie',
      radius: ['45%', '70%'],
      center: ['35%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 2 },
      label: { show: false },
      emphasis: { label: { show: true, fontWeight: 'bold', fontSize: 13 } },
      data
    }]
  })
}

function handleResize() {
  statusChart?.resize()
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  fetchData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  statusChart?.dispose()
})
</script>

<style lang="scss" scoped>
.advertising-overview-page { padding: 16px; }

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

.chart-row { margin-bottom: 16px; }

.chart-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);
  height: 360px;

  .chart-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
  .chart-canvas { height: calc(100% - 30px); min-height: 280px; }
}

.kpi-detail-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 24px;
  box-shadow: var(--shadow-sm);
  height: 360px;
  display: flex;
  flex-direction: column;
  justify-content: center;

  .detail-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px 0;
    border-bottom: 1px solid var(--border-light);

    &:last-child { border-bottom: none; }
  }

  .detail-label { font-size: 14px; color: var(--text-secondary); }
  .detail-value { font-size: 20px; font-weight: 700; color: var(--text-primary); }
  .detail-value.primary { color: var(--primary); }
  .detail-value.success { color: var(--success); }
  .detail-value.warning { color: var(--warning); }
}
</style>
