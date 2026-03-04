<template>
  <div class="progress-overview" v-loading="loading">
    <!-- KPI Cards -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.leasing.totalShops') }}</div>
          <div class="kpi-value">{{ kpiData.totalShops ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.leasing.signRate') }}</div>
          <div class="kpi-value primary">{{ formatPercent(kpiData.signingRate) }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.leasing.openRate') }}</div>
          <div class="kpi-value success">{{ formatPercent(kpiData.openingRate) }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.leasing.activeIntentions') }}</div>
          <div class="kpi-value warning">{{ kpiData.activeIntentions ?? '-' }}</div>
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

const { t } = useI18n()

// Loading state
const loading = ref(false)

// KPI data
const kpiData = ref({
  totalShops: null,
  signingRate: null,
  openingRate: null,
  activeIntentions: null
})

// Chart DOM refs
const pieChartRef = ref(null)
const barChartRef = ref(null)
const stackedBarChartRef = ref(null)

// Chart instances
let pieChart = null
let barChart = null
let stackedBarChart = null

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

// Fetch data
async function fetchData() {
  loading.value = true
  try {
    const res = await getLeasingProgress()
    const data = res.data || res
    // Populate KPI — backend returns signRate / openRate (not signingRate / openingRate)
    kpiData.value = {
      totalShops: data.totalShops ?? 0,
      signingRate: data.signRate ?? 0,
      openingRate: data.openRate ?? 0,
      activeIntentions: data.activeIntentions ?? 0
    }
    // Render charts — backend field names: floorSignRates / businessTypeSigns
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
  if (!pieChart) {
    pieChart = echarts.init(pieChartRef.value)
  }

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
      textStyle: { fontSize: 12, color: '#606266' }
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
          color: '#606266'
        },
        labelLine: {
          show: true,
          length: 10,
          length2: 8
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
  if (!barChart) {
    barChart = echarts.init(barChartRef.value)
  }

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
        color: '#606266',
        rotate: floors.length > 6 ? 30 : 0
      },
      axisTick: { alignWithLabel: true }
    },
    yAxis: {
      type: 'value',
      max: 100,
      axisLabel: {
        fontSize: 12,
        color: '#909399',
        formatter: '{value}%'
      },
      splitLine: { lineStyle: { type: 'dashed', color: '#E4E7ED' } }
    },
    series: [
      {
        type: 'bar',
        data: rates,
        barWidth: '45%',
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#409EFF' },
            { offset: 1, color: '#79bbff' }
          ]),
          borderRadius: [4, 4, 0, 0]
        },
        label: {
          show: true,
          position: 'top',
          formatter: '{c}%',
          fontSize: 11,
          color: '#606266'
        }
      }
    ]
  }
  barChart.setOption(option, true)
}

// ==================== Stacked Bar: Business Type Signing ====================
function renderStackedBarChart(businessTypes) {
  if (!stackedBarChartRef.value) return
  if (!stackedBarChart) {
    stackedBarChart = echarts.init(stackedBarChartRef.value)
  }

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
      textStyle: { fontSize: 12, color: '#606266' },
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
        color: '#606266',
        rotate: categories.length > 6 ? 30 : 0
      },
      axisTick: { alignWithLabel: true }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        fontSize: 12,
        color: '#909399'
      },
      splitLine: { lineStyle: { type: 'dashed', color: '#E4E7ED' } }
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
          color: '#E4E7ED',
          borderRadius: [4, 4, 0, 0]
        },
        label: {
          show: true,
          position: 'inside',
          formatter: (params) => params.value > 0 ? params.value : '',
          fontSize: 11,
          color: '#909399'
        }
      }
    ]
  }
  stackedBarChart.setOption(option, true)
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
    }

    .kpi-value {
      font-size: 28px;
      font-weight: 700;
      color: var(--text-primary);

      &.primary {
        color: var(--primary);
      }

      &.success {
        color: #67C23A;
      }

      &.warning {
        color: #E6A23C;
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
