<template>
  <div class="progress-overview" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI Cards -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">总铺位数</div>
          <div class="kpi-value">{{ kpiData.totalShops ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">签约率</div>
          <div class="kpi-value primary">{{ formatPercent(kpiData.signingRate) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">开业率</div>
          <div class="kpi-value success">{{ formatPercent(kpiData.openingRate) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">剩余可租面积(m²)</div>
          <div class="kpi-value warning">{{ formatNum(kpiData.remainingRentableArea) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">空置铺位</div>
          <div class="kpi-value danger">{{ kpiData.vacantShopCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">平均签约周期(天)</div>
          <div class="kpi-value">{{ kpiData.avgSigningCycleDays ?? '-' }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- Charts -->
    <el-row :gutter="16" class="charts-row">
      <!-- Pie: Leasing Progress Distribution -->
      <el-col :span="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.leasing.progressDistribution') }}</div>
          <div ref="pieChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- Bar: Floor Signing Rate -->
      <el-col :span="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.leasing.floorSignRate') }}</div>
          <div ref="barChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- Stacked Bar: Business Type Signing -->
      <el-col :span="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.leasing.bizSignStats') }}</div>
          <div ref="stackedBarChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getLeasingProgress } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'
import { ElMessage } from 'element-plus'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()

// Loading state
const loading = ref(false)

// KPI data
const kpiData = ref({
  totalShops: null,
  signingRate: null,
  openingRate: null,
  activeIntentions: null,
  remainingRentableArea: null,
  vacantShopCount: null,
  avgSigningCycleDays: null
})

// Chart DOM refs
const pieChartRef = ref(null)
const barChartRef = ref(null)
const stackedBarChartRef = ref(null)
const filterRef = ref(null)

// Chart instances
let pieChart = null
let barChart = null
let stackedBarChart = null

// 导出用的楼层签约率数据
const floorSignRates = ref([])

// Status color mapping
const STATUS_COLORS = {
  ENTERED: '#67C23A',
  RENOVATING: '#E6A23C',
  SIGNED: '#409EFF',
  ACTIVE: '#F56C6C',
  NEGOTIATING: '#909399',
  VACANT: '#C0C4CC',
  RESERVED: '#8E44AD',
  MAINTENANCE: '#E74C3C'
}

// Status label mapping (i18n keys)
const STATUS_LABELS = {
  ENTERED: 'report.leasing.statusEntered',
  RENOVATING: 'report.leasing.statusRenovating',
  SIGNED: 'report.leasing.statusSigned',
  ACTIVE: 'report.leasing.statusActive',
  NEGOTIATING: 'report.leasing.statusNegotiating',
  VACANT: 'report.leasing.statusVacant',
  RESERVED: 'report.leasing.statusReserved',
  MAINTENANCE: 'report.leasing.statusMaintenance'
}

// Format percentage
function formatPercent(val) {
  if (val === null || val === undefined) return '-'
  return `${Number(val).toFixed(1)}%`
}

// Format number
function formatNum(val) {
  if (val === null || val === undefined) return '-'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 0 })
}

// Fetch data
async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getLeasingProgress(params)
    const data = res.data || res
    // Populate KPI — backend returns signRate / openRate (not signingRate / openingRate)
    kpiData.value = {
      totalShops: data.totalShops ?? 0,
      signingRate: data.signRate ?? 0,
      openingRate: data.openRate ?? 0,
      activeIntentions: data.activeIntentions ?? 0,
      remainingRentableArea: data.remainingRentableArea ?? null,
      vacantShopCount: data.vacantShopCount ?? null,
      avgSigningCycleDays: data.avgSigningCycleDays != null ? Number(data.avgSigningCycleDays).toFixed(0) : null
    }
    // Render charts — backend field names: floorSignRates / businessTypeSigns
    floorSignRates.value = data.floorSignRates || []
    nextTick(() => {
      renderPieChart(data.progressDistribution || [])
      renderBarChart(data.floorSignRates || [])
      renderStackedBarChart(data.businessTypeSigns || [])
    })
  } catch (err) {
    console.error('Failed to load leasing progress:', err)
  } finally {
    loading.value = false
  }
}

// ==================== Pie Chart: Progress Distribution ====================
function renderPieChart(distribution) {
  if (!pieChartRef.value) return
  // Check DOM has proper dimensions
  if (pieChartRef.value.clientWidth === 0 || pieChartRef.value.clientHeight === 0) {
    setTimeout(() => renderPieChart(distribution), 100)
    return
  }
  if (!pieChart) {
    pieChart = echarts.init(pieChartRef.value)
  }

  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#94A3B8' : '#606266'
  const labelColor = isDark ? '#CBD5E1' : '#606266'

  const seriesData = distribution.map(item => ({
    name: t(STATUS_LABELS[item.status] || item.status),
    value: item.count,
    itemStyle: { color: STATUS_COLORS[item.status] || '#C0C4CC' }
  }))

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'horizontal',
      bottom: 0,
      itemWidth: 12,
      itemHeight: 12,
      textStyle: { fontSize: 12, color: textColor }
    },
    series: [
      {
        type: 'pie',
        radius: ['40%', '65%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        label: {
          show: true,
          formatter: '{b}\n{d}%',
          fontSize: 11,
          color: labelColor
        },
        labelLine: {
          show: true,
          length: 10,
          length2: 8,
          lineStyle: { color: isDark ? '#1E3048' : '#DCDFE6' }
        },
        data: seriesData
      }
    ]
  }
  pieChart.setOption(option, true)
}

// ==================== Bar Chart: Floor Signing Rate ====================
function renderBarChart(floorRates) {
  if (!barChartRef.value) return
  // Check DOM has proper dimensions
  if (barChartRef.value.clientWidth === 0 || barChartRef.value.clientHeight === 0) {
    setTimeout(() => renderBarChart(floorRates), 100)
    return
  }
  if (!barChart) {
    barChart = echarts.init(barChartRef.value)
  }

  const isDark = document.documentElement.classList.contains('dark')
  const axisTextColor = isDark ? '#94A3B8' : '#606266'
  const labelColor = isDark ? '#CBD5E1' : '#606266'

  const floors = floorRates.map(item => item.floorName)
  const rates = floorRates.map(item => item.signRate)

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}: {c}%'
    },
    grid: {
      left: '8%',
      right: '8%',
      bottom: '12%',
      top: '12%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: floors,
      axisLabel: {
        fontSize: 12,
        color: axisTextColor,
        rotate: floors.length > 6 ? 30 : 0
      },
      axisTick: { alignWithLabel: true }
    },
    yAxis: {
      type: 'value',
      max: 100,
      axisLabel: {
        fontSize: 12,
        color: axisTextColor,
        formatter: '{value}%'
      },
      splitLine: { lineStyle: { type: 'dashed', color: isDark ? '#1E3048' : '#E4E7ED' } }
    },
    series: [
      {
        type: 'bar',
        data: rates,
        barWidth: '45%',
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#409EFF' },
            { offset: 1, color: isDark ? '#79bbff' : '#79bbff' }
          ]),
          borderRadius: [4, 4, 0, 0]
        },
        label: {
          show: true,
          position: 'top',
          formatter: '{c}%',
          fontSize: 11,
          color: labelColor
        }
      }
    ]
  }
  barChart.setOption(option, true)
}

// ==================== Stacked Bar: Business Type Signing ====================
function renderStackedBarChart(businessTypes) {
  if (!stackedBarChartRef.value) return
  // Check DOM has proper dimensions
  if (stackedBarChartRef.value.clientWidth === 0 || stackedBarChartRef.value.clientHeight === 0) {
    setTimeout(() => renderStackedBarChart(businessTypes), 100)
    return
  }
  if (!stackedBarChart) {
    stackedBarChart = echarts.init(stackedBarChartRef.value)
  }

  const isDark = document.documentElement.classList.contains('dark')
  const axisTextColor = isDark ? '#94A3B8' : '#606266'
  const labelColor = isDark ? '#CBD5E1' : '#606266'

  const categories = businessTypes.map(item => item.businessType)
  const signedData = businessTypes.map(item => item.signed)
  const unsignedData = businessTypes.map(item => item.unsigned)

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' }
    },
    legend: {
      bottom: 0,
      itemWidth: 12,
      itemHeight: 12,
      textStyle: { fontSize: 12, color: axisTextColor },
      data: [t('report.leasing.signed'), t('report.leasing.unsigned')]
    },
    grid: {
      left: '8%',
      right: '8%',
      bottom: '15%',
      top: '12%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: categories,
      axisLabel: {
        fontSize: 12,
        color: axisTextColor,
        rotate: categories.length > 6 ? 30 : 0
      },
      axisTick: { alignWithLabel: true }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        fontSize: 12,
        color: axisTextColor
      },
      splitLine: { lineStyle: { type: 'dashed', color: isDark ? '#1E3048' : '#E4E7ED' } }
    },
    series: [
      {
        name: t('report.leasing.signed'),
        type: 'bar',
        stack: 'total',
        data: signedData,
        barWidth: '45%',
        itemStyle: {
          color: '#409EFF',
          borderRadius: [0, 0, 0, 0]
        },
        label: {
          show: true,
          position: 'inside',
          formatter: (params) => params.value > 0 ? params.value : '',
          fontSize: 11,
          color: '#fff'
        }
      },
      {
        name: t('report.leasing.unsigned'),
        type: 'bar',
        stack: 'total',
        data: unsignedData,
        itemStyle: {
          color: isDark ? '#1E3048' : '#E4E7ED',
          borderRadius: [4, 4, 0, 0]
        },
        label: {
          show: true,
          position: 'inside',
          formatter: (params) => params.value > 0 ? params.value : '',
          fontSize: 11,
          color: labelColor
        }
      }
    ]
  }
  stackedBarChart.setOption(option, true)
}

// 筛选
const handleSearch = (params) => { fetchData(params) }

// 导出 Excel
function handleExport() {
  const data = floorSignRates.value
  if (!data || data.length === 0) {
    ElMessage.warning('暂无数据可导出')
    return
  }
  const columns = [
    { key: 'floorName', title: '楼层' },
    { key: 'signRate', title: '签约率(%)' },
    { key: 'total', title: '总铺位' },
    { key: 'signed', title: '已签约' },
    { key: 'unsigned', title: '未签约' }
  ]
  exportToExcel(data, columns, '招商进度总览')
  ElMessage.success('导出成功')
}

// Handle window resize
function handleResize() {
  pieChart?.resize()
  barChart?.resize()
  stackedBarChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  pieChart?.dispose()
  barChart?.dispose()
  stackedBarChart?.dispose()
  pieChart = null
  barChart = null
  stackedBarChart = null
})
</script>

<style scoped lang="scss">
.progress-overview {
  padding: 16px;
  background: var(--bg-section);
  min-height: calc(100vh - 120px);
}

.kpi-row {
  margin-bottom: 16px;

  .kpi-card {
    background: var(--bg-card);
    border-radius: 8px;
    padding: 20px;
    min-height: 100px;
    text-align: center;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
    transition: box-shadow 0.2s;

    &:hover {
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
    }

    .kpi-label {
      font-size: 13px;
      color: var(--text-secondary);
      margin-bottom: 8px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .kpi-value {
      font-size: 28px;
      font-weight: 700;
      color: var(--text-primary);

      &.primary {
        color: var(--primary);
      }

      &.success {
        color: var(--success);
      }

      &.warning {
        color: var(--warning);
      }

      &.danger {
        color: var(--danger);
      }
    }
  }
}

.charts-row {
  .chart-card {
    background: var(--bg-card);
    border-radius: 8px;
    padding: 16px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);

    .chart-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 12px;
      padding-left: 4px;
    }

    .chart-canvas {
      height: 350px;
    }
  }
}
</style>
