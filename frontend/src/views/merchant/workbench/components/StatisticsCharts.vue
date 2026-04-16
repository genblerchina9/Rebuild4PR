<template>
  <div class="statistics-charts" v-loading="loading">
    <div class="charts-header">
      <h3>{{ t('merchant.workbench.statisticsTitle') }}</h3>
      <el-button icon="Refresh" text @click="handleRefresh">{{ t('common.refresh') }}</el-button>
    </div>

    <div class="charts-container">
      <!-- 签约率饼图 -->
      <div class="chart-item">
        <h4>{{ t('merchant.workbench.chartProgress') }}</h4>
        <div ref="progressChartRef" class="chart-canvas"></div>
      </div>

      <!-- 业态分布饼图 -->
      <div class="chart-item">
        <h4>{{ t('merchant.workbench.chartBusinessType') }}</h4>
        <div ref="businessTypeChartRef" class="chart-canvas"></div>
      </div>

      <!-- 出租率柱状图 -->
      <div class="chart-item">
        <h4>{{ t('merchant.workbench.chartLeaseRate') }}</h4>
        <div ref="leaseRateChartRef" class="chart-canvas"></div>
      </div>

      <!-- 面积统计 -->
      <div class="chart-item stat-card">
        <h4>{{ t('merchant.workbench.chartArea') }}</h4>
        <div class="stat-content">
          <div class="stat-row">
            <span class="stat-label">{{ t('merchant.workbench.totalArea') }}</span>
            <span class="stat-value">{{ formatArea(statistics?.totalArea) }}</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ t('merchant.workbench.rentedArea') }}</span>
            <span class="stat-value success">{{ formatArea(statistics?.rentedArea) }}</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ t('merchant.workbench.vacantArea') }}</span>
            <span class="stat-value warning">{{ formatArea(statistics?.vacantArea) }}</span>
          </div>
          <div class="stat-row">
            <span class="stat-label">{{ t('merchant.workbench.leaseRate') }}</span>
            <span class="stat-value primary">{{ formatPercent(statistics?.leaseRate) }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'

const props = defineProps({
  statistics: {
    type: Object,
    default: null
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const { t } = useI18n()
const emit = defineEmits(['refresh'])

// 获取适配深色模式的文字/分割线颜色
function getChartTextColor() {
  return getComputedStyle(document.documentElement).getPropertyValue('--text-regular').trim() || '#333'
}
function getChartMutedColor() {
  return getComputedStyle(document.documentElement).getPropertyValue('--text-secondary').trim() || '#999'
}
function getChartBorderColor() {
  return getComputedStyle(document.documentElement).getPropertyValue('--border-base').trim() || '#ccc'
}

// 图表DOM引用
const progressChartRef = ref(null)
const businessTypeChartRef = ref(null)
const leaseRateChartRef = ref(null)

// 图表实例
let progressChart = null
let businessTypeChart = null
let leaseRateChart = null

// 初始化招商进度饼图
function initProgressChart() {
  if (!progressChartRef.value) return
  if (progressChartRef.value.clientWidth === 0 || progressChartRef.value.clientHeight === 0) {
    setTimeout(() => initProgressChart(), 100)
    return
  }

  progressChart = echarts.init(progressChartRef.value)

  const data = props.statistics?.progressDistribution || [
    { name: t('merchant.workbench.progressSigned'), value: 0, color: '#67C23A' },
    { name: t('merchant.workbench.progressActive'), value: 0, color: '#E6A23C' },
    { name: t('merchant.workbench.progressNegotiating'), value: 0, color: '#F9C74F' },
    { name: t('merchant.workbench.progressVacant'), value: 0, color: '#409EFF' }
  ]

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)',
      backgroundColor: 'rgba(0,0,0,0.7)',
      textStyle: { color: '#fff' }
    },
    legend: {
      orient: 'horizontal',
      bottom: 0,
      itemWidth: 12,
      itemHeight: 12,
      textStyle: { fontSize: 12, color: getChartTextColor() }
    },
    series: [
      {
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        label: {
          show: false
        },
        labelLine: {
          show: false
        },
        data: data.map(item => ({
          name: item.name,
          value: item.value,
          itemStyle: { color: item.color }
        }))
      }
    ]
  }

  progressChart.setOption(option)
}

// 初始化业态分布饼图
function initBusinessTypeChart() {
  if (!businessTypeChartRef.value) return
  if (businessTypeChartRef.value.clientWidth === 0 || businessTypeChartRef.value.clientHeight === 0) {
    setTimeout(() => initBusinessTypeChart(), 100)
    return
  }

  businessTypeChart = echarts.init(businessTypeChartRef.value)

  const data = props.statistics?.businessTypeDistribution || [
    { name: t('merchant.workbench.businessRetail'), value: 0, color: '#409EFF' },
    { name: t('merchant.workbench.businessFood'), value: 0, color: '#E6A23C' },
    { name: t('merchant.workbench.businessEntertainment'), value: 0, color: '#9B59B6' },
    { name: t('merchant.workbench.businessService'), value: 0, color: '#67C23A' },
    { name: t('merchant.workbench.businessNone'), value: 0, color: '#DCDFE6' }
  ]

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
      textStyle: { fontSize: 12 }
    },
    series: [
      {
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        label: {
          show: false
        },
        labelLine: {
          show: false
        },
        data: data.map(item => ({
          name: item.name,
          value: item.value,
          itemStyle: { color: item.color }
        }))
      }
    ]
  }

  businessTypeChart.setOption(option)
}

// 初始化出租率柱状图
function initLeaseRateChart() {
  if (!leaseRateChartRef.value) return
  if (leaseRateChartRef.value.clientWidth === 0 || leaseRateChartRef.value.clientHeight === 0) {
    setTimeout(() => initLeaseRateChart(), 100)
    return
  }

  leaseRateChart = echarts.init(leaseRateChartRef.value)

  const data = props.statistics?.floorLeaseRates || [
    { floor: '1F', rate: 0 },
    { floor: '2F', rate: 0 },
    { floor: '3F', rate: 0 }
  ]

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}: {c}%'
    },
    grid: {
      left: '10%',
      right: '10%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: data.map(item => item.floor),
      axisLabel: { fontSize: 12 }
    },
    yAxis: {
      type: 'value',
      max: 100,
      axisLabel: {
        fontSize: 12,
        formatter: '{value}%'
      }
    },
    series: [
      {
        type: 'bar',
        data: data.map(item => item.rate),
        barWidth: '50%',
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#409EFF' },
            { offset: 1, color: '#67C23A' }
          ]),
          borderRadius: [4, 4, 0, 0]
        },
        label: {
          show: true,
          position: 'top',
          formatter: '{c}%',
          fontSize: 11
        }
      }
    ]
  }

  leaseRateChart.setOption(option)
}

// 更新所有图表
function updateCharts() {
  if (progressChart) {
    const data = props.statistics?.progressDistribution || []
    progressChart.setOption({
      series: [{
        data: data.map(item => ({
          name: item.name,
          value: item.value,
          itemStyle: { color: item.color }
        }))
      }]
    })
  }

  if (businessTypeChart) {
    const data = props.statistics?.businessTypeDistribution || []
    businessTypeChart.setOption({
      series: [{
        data: data.map(item => ({
          name: item.name,
          value: item.value,
          itemStyle: { color: item.color }
        }))
      }]
    })
  }

  if (leaseRateChart) {
    const data = props.statistics?.floorLeaseRates || []
    leaseRateChart.setOption({
      xAxis: { data: data.map(item => item.floor) },
      series: [{ data: data.map(item => item.rate) }]
    })
  }
}

// 格式化面积
function formatArea(area) {
  if (area === null || area === undefined) return '-'
  return `${area.toLocaleString()} ㎡`
}

// 格式化百分比
function formatPercent(rate) {
  if (rate === null || rate === undefined) return '-'
  return `${(rate * 100).toFixed(1)}%`
}

// 刷新
function handleRefresh() {
  emit('refresh')
}

// 调整图表大小
function handleResize() {
  progressChart?.resize()
  businessTypeChart?.resize()
  leaseRateChart?.resize()
}

// 监听统计数据变化
watch(() => props.statistics, () => {
  nextTick(() => {
    updateCharts()
  })
}, { deep: true })

onMounted(() => {
  nextTick(() => {
    initProgressChart()
    initBusinessTypeChart()
    initLeaseRateChart()
  })
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  progressChart?.dispose()
  businessTypeChart?.dispose()
  leaseRateChart?.dispose()
})
</script>

<style scoped lang="scss">
.statistics-charts {
  background: var(--bg-card);
  height: 100%;

  .charts-header {
    padding: 12px 16px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    border-bottom: 1px solid var(--border-base);

    h3 {
      margin: 0;
      font-size: 15px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }

  .charts-container {
    display: flex;
    flex-wrap: wrap;
    padding: 24px;
    gap: 24px;

    .chart-item {
      flex: 1 1 280px;
      min-width: 250px;
      background: var(--bg-muted);
      border-radius: 8px;
      padding: 12px;

      h4 {
        margin: 0 0 8px 0;
        font-size: 13px;
        font-weight: 600;
        color: var(--text-regular);
        text-align: center;
      }

      .chart-canvas {
        height: 260px;
      }
    }

    .stat-card {
      .stat-content {
        padding: 16px 8px;

        .stat-row {
          display: flex;
          justify-content: space-between;
          align-items: center;
          padding: 8px 0;
          border-bottom: 1px dashed var(--border-base);

          &:last-child {
            border-bottom: none;
          }

          .stat-label {
            font-size: 13px;
            color: var(--text-secondary);
          }

          .stat-value {
            font-size: 15px;
            font-weight: 600;
            color: var(--text-primary);

            &.success {
              color: #67C23A;
            }

            &.warning {
              color: #E6A23C;
            }

            &.primary {
              color: var(--primary);
            }
          }
        }
      }
    }
  }
}
</style>
