<template>
  <div class="revenue-monthly-page">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      date-type="monthrange"
      date-label="统计月份"
      show-building
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI 卡片行 -->
    <el-row :gutter="16" class="kpi-cards">
      <el-col :span="6">
        <div class="kpi-card receivable">
          <div class="kpi-icon">
            <Icon name="Receipt" :size="22" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.revenue.receivableTotal') }}</div>
            <div class="kpi-value">{{ formatMoney(kpiData.receivableTotal) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card received">
          <div class="kpi-icon">
            <Icon name="CheckCircle" :size="22" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.revenue.receivedAmount') }}</div>
            <div class="kpi-value">{{ formatMoney(kpiData.receivedAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card arrears">
          <div class="kpi-icon">
            <Icon name="AlertCircle" :size="22" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.revenue.arrearsAmount') }}</div>
            <div class="kpi-value">{{ formatMoney(kpiData.arrearsAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card collection-rate">
          <div class="kpi-icon">
            <Icon name="TrendingUp" :size="22" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.revenue.collectionRate') }}</div>
            <div class="kpi-value">{{ formatPercent(kpiData.collectionRate) }}</div>
          </div>
        </div>
      </el-col>
    </el-row>
    <el-row :gutter="16" class="kpi-cards" style="margin-top: 8px">
      <el-col :span="12">
        <div class="kpi-card" :class="{ 'kpi-up': kpiData.momGrowth >= 0, 'kpi-down': kpiData.momGrowth < 0 }">
          <div class="kpi-icon">
            <Icon :name="kpiData.momGrowth >= 0 ? 'ArrowUpRight' : 'ArrowDownRight'" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">收入环比</div>
            <div class="kpi-value">{{ kpiData.momGrowth != null ? (kpiData.momGrowth >= 0 ? '+' : '') + Number(kpiData.momGrowth).toFixed(1) + '%' : '--' }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="kpi-card" :class="{ 'kpi-up': kpiData.yoyGrowth >= 0, 'kpi-down': kpiData.yoyGrowth < 0 }">
          <div class="kpi-icon">
            <Icon :name="kpiData.yoyGrowth >= 0 ? 'ArrowUpRight' : 'ArrowDownRight'" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">收入同比</div>
            <div class="kpi-value">{{ kpiData.yoyGrowth != null ? (kpiData.yoyGrowth >= 0 ? '+' : '') + Number(kpiData.yoyGrowth).toFixed(1) + '%' : '--' }}</div>
          </div>
        </div>
      </el-col>
    </el-row>
    <el-row :gutter="16" class="chart-row">
      <el-col :span="14">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.revenue.trendTitle') }}</div>
          <div ref="trendChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.revenue.compositionTitle') }}</div>
          <div ref="pieChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 楼层收入对比柱状图 -->
    <div class="chart-card floor-chart-card">
      <div class="chart-title">{{ t('report.revenue.floorCompareTitle') }}</div>
      <div ref="floorChartRef" class="chart-canvas"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getRevenueMonthly } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'
import { ElMessage } from 'element-plus'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()

// KPI 数据
const kpiData = ref({
  receivableTotal: 0,
  receivedAmount: 0,
  arrearsAmount: 0,
  collectionRate: 0,
  momGrowth: null,
  yoyGrowth: null
})

// 图表 DOM 引用
const trendChartRef = ref(null)
const pieChartRef = ref(null)
const floorChartRef = ref(null)
const filterRef = ref(null)

// 图表实例
let trendChart = null
let pieChart = null
let floorChart = null

// 导出用的月度趋势数据
const monthlyTrends = ref([])

// 格式化金额（千分位）
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '--'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 格式化百分比
const formatPercent = (rate) => {
  if (rate === null || rate === undefined) return '--'
  return `${Number(rate).toFixed(1)}%`
}

// tooltip 金额格式化器
const tooltipMoneyFormatter = (value) => {
  if (value === null || value === undefined) return '--'
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 初始化月度趋势折线图
function initTrendChart(data) {
  if (!trendChartRef.value) return
  if (trendChartRef.value.clientWidth === 0 || trendChartRef.value.clientHeight === 0) {
    setTimeout(() => initTrendChart(data), 100)
    return
  }

  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const axisTextColor = isDark ? '#94A3B8' : '#909399'
  const splitLineColor = isDark ? '#1E3048' : '#F2F6FC'
  const legendColor = isDark ? '#94A3B8' : '#606266'

  const months = data?.months || []
  const receivableData = data?.receivable || []
  const receivedData = data?.received || []

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        let html = `<div style="font-weight:600;margin-bottom:4px;">${params[0].axisValue}</div>`
        params.forEach((item) => {
          html += `<div style="display:flex;align-items:center;gap:6px;">
            <span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:${item.color};"></span>
            <span>${item.seriesName}:&nbsp;<b>${tooltipMoneyFormatter(item.value)}</b> ${t('common.yuan')}</span>
          </div>`
        })
        return html
      }
    },
    legend: {
      data: [t('report.revenue.receivable'), t('report.revenue.received')],
      bottom: 0,
      itemWidth: 14,
      itemHeight: 10,
      textStyle: { fontSize: 12, color: legendColor }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '14%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: months,
      axisLabel: { fontSize: 11, color: axisTextColor },
      axisLine: { lineStyle: { color: isDark ? '#1E3048' : '#E4E7ED' } }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        fontSize: 11,
        color: axisTextColor,
        formatter: (value) => {
          if (value >= 10000) return (value / 10000).toFixed(0) + t('report.revenue.tenThousand')
          return value
        }
      },
      splitLine: { lineStyle: { color: splitLineColor, type: 'dashed' } }
    },
    series: [
      {
        name: t('report.revenue.receivable'),
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { width: 2, color: '#409EFF' },
        itemStyle: { color: '#409EFF' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(64,158,255,0.25)' },
            { offset: 1, color: 'rgba(64,158,255,0.02)' }
          ])
        },
        data: receivableData
      },
      {
        name: t('report.revenue.received'),
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { width: 2, color: '#67C23A' },
        itemStyle: { color: '#67C23A' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(103,194,58,0.25)' },
            { offset: 1, color: 'rgba(103,194,58,0.02)' }
          ])
        },
        data: receivedData
      }
    ]
  }

  trendChart.setOption(option)
}

// 初始化费用项目构成饼图
function initPieChart(data) {
  if (!pieChartRef.value) return
  if (pieChartRef.value.clientWidth === 0 || pieChartRef.value.clientHeight === 0) {
    setTimeout(() => initPieChart(data), 100)
    return
  }

  if (pieChart) pieChart.dispose()
  pieChart = echarts.init(pieChartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const labelColor = isDark ? '#CBD5E1' : '#606266'

  const pieData = data?.composition || [
    { name: t('report.revenue.fixedRent'), value: 0 },
    { name: t('report.revenue.propertyFee'), value: 0 },
    { name: t('report.revenue.promotionFund'), value: 0 },
    { name: t('report.revenue.otherFee'), value: 0 }
  ]

  const colorPalette = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C']

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        return `<div style="font-weight:600;margin-bottom:4px;">${params.name}</div>
          <div>${tooltipMoneyFormatter(params.value)} ${t('common.yuan')} (${params.percent}%)</div>`
      }
    },
    legend: {
      orient: 'horizontal',
      bottom: 0,
      itemWidth: 12,
      itemHeight: 12,
      textStyle: { fontSize: 12, color: isDark ? '#94A3B8' : '#606266' }
    },
    series: [
      {
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        roseType: 'area',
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
          length2: 12,
          lineStyle: { color: isDark ? '#1E3048' : '#DCDFE6' }
        },
        data: pieData.map((item, index) => ({
          name: item.name,
          value: item.value,
          itemStyle: { color: colorPalette[index % colorPalette.length] }
        }))
      }
    ]
  }

  pieChart.setOption(option)
}

// 初始化楼层收入对比柱状图
function initFloorChart(data) {
  if (!floorChartRef.value) return
  if (floorChartRef.value.clientWidth === 0 || floorChartRef.value.clientHeight === 0) {
    setTimeout(() => initFloorChart(data), 100)
    return
  }

  if (floorChart) floorChart.dispose()
  floorChart = echarts.init(floorChartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const axisTextColor = isDark ? '#94A3B8' : '#909399'
  const splitLineColor = isDark ? '#1E3048' : '#F2F6FC'

  const floors = data?.floors || []
  const floorReceivable = data?.floorReceivable || []
  const floorReceived = data?.floorReceived || []

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params) => {
        let html = `<div style="font-weight:600;margin-bottom:4px;">${params[0].axisValue}</div>`
        params.forEach((item) => {
          html += `<div style="display:flex;align-items:center;gap:6px;">
            <span style="display:inline-block;width:10px;height:10px;border-radius:2px;background:${item.color};"></span>
            <span>${item.seriesName}:&nbsp;<b>${tooltipMoneyFormatter(item.value)}</b> ${t('common.yuan')}</span>
          </div>`
        })
        return html
      }
    },
    legend: {
      data: [t('report.revenue.receivable'), t('report.revenue.received')],
      bottom: 0,
      itemWidth: 14,
      itemHeight: 10,
      textStyle: { fontSize: 12, color: isDark ? '#94A3B8' : '#606266' }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '14%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: floors,
      axisLabel: { fontSize: 11, color: axisTextColor },
      axisLine: { lineStyle: { color: isDark ? '#1E3048' : '#E4E7ED' } }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        fontSize: 11,
        color: axisTextColor,
        formatter: (value) => {
          if (value >= 10000) return (value / 10000).toFixed(0) + t('report.revenue.tenThousand')
          return value
        }
      },
      splitLine: { lineStyle: { color: splitLineColor, type: 'dashed' } }
    },
    series: [
      {
        name: t('report.revenue.receivable'),
        type: 'bar',
        barWidth: 20,
        itemStyle: {
          color: '#409EFF',
          borderRadius: [3, 3, 0, 0]
        },
        data: floorReceivable
      },
      {
        name: t('report.revenue.received'),
        type: 'bar',
        barWidth: 20,
        itemStyle: {
          color: '#67C23A',
          borderRadius: [3, 3, 0, 0]
        },
        data: floorReceived
      }
    ]
  }

  floorChart.setOption(option)
}

// 加载数据
const loadData = async (params = {}) => {
  try {
    const res = await getRevenueMonthly(params)
    const data = res.data || res
    if (!data) return

    // KPI 数据 — backend: totalReceivable / totalReceived / outstanding / collectionRate
    kpiData.value = {
      receivableTotal: data.totalReceivable ?? 0,
      receivedAmount: data.totalReceived ?? 0,
      arrearsAmount: data.outstanding ?? 0,
      collectionRate: data.collectionRate ?? 0,
      momGrowth: data.momGrowth ?? null,
      yoyGrowth: data.yoyGrowth ?? null
    }

    // 转换 monthlyTrends[] → { months, receivable, received }
    const trends = data.monthlyTrends || []
    monthlyTrends.value = trends
    const trendData = {
      months: trends.map(t => t.yearMonth),
      receivable: trends.map(t => Number(t.receivable || 0)),
      received: trends.map(t => Number(t.received || 0))
    }

    // 转换 feeItemBreakdowns[] → composition[]
    const breakdowns = data.feeItemBreakdowns || []
    const pieData = {
      composition: breakdowns.map(b => ({ name: b.feeItemName, value: Number(b.amount || 0) }))
    }

    // 转换 floorRevenues[] → { floors, floorReceivable, floorReceived }
    const floors = data.floorRevenues || []
    const floorData = {
      floors: floors.map(f => f.floorName),
      floorReceivable: floors.map(f => Number(f.receivable || 0)),
      floorReceived: floors.map(f => Number(f.received || 0))
    }

    // 初始化图表
    nextTick(() => {
      initTrendChart(trendData)
      initPieChart(pieData)
      initFloorChart(floorData)
    })
  } catch (error) {
    console.error('Load revenue monthly data failed:', error)
    // 即使失败也初始化空图表
    nextTick(() => {
      initTrendChart(null)
      initPieChart(null)
      initFloorChart(null)
    })
  }
}

// 筛选
const handleSearch = (params) => { loadData(params) }

// 导出 Excel
function handleExport() {
  const data = monthlyTrends.value
  if (!data || data.length === 0) {
    ElMessage.warning('暂无数据可导出')
    return
  }
  const columns = [
    { key: 'yearMonth', title: '月份' },
    { key: 'receivable', title: '应收金额' },
    { key: 'received', title: '已收金额' }
  ]
  exportToExcel(data, columns, '月度营收报表')
  ElMessage.success('导出成功')
}

// 窗口 resize 处理
function handleResize() {
  trendChart?.resize()
  pieChart?.resize()
  floorChart?.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
  floorChart?.dispose()
})
</script>

<style lang="scss" scoped>
.revenue-monthly-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  // KPI 卡片行
  .kpi-cards {
    margin-bottom: 16px;

    .kpi-card {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 20px;
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;
      transition: box-shadow 0.2s;

      &:hover {
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
      }

      &.kpi-up { border-left: 3px solid var(--success); }
      &.kpi-down { border-left: 3px solid var(--danger); }

      .kpi-icon {
        width: 48px;
        height: 48px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;
      }

      .kpi-content {
        flex: 1;
        min-width: 0;

        .kpi-label {
          font-size: 13px;
          color: var(--text-secondary);
          margin-bottom: 6px;
        }

        .kpi-value {
          font-size: 22px;
          font-weight: 700;
          color: var(--text-primary);
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }
      }

      // 应收 - 蓝色
      &.receivable {
        .kpi-icon {
          background: var(--bg-info-light);
          color: var(--primary);
        }
        .kpi-value {
          color: var(--primary);
        }
      }

      // 已收 - 绿色
      &.received {
        .kpi-icon {
          background: var(--bg-success-light);
          color: var(--success);
        }
        .kpi-value {
          color: var(--success);
        }
      }

      // 欠收 - 红色
      &.arrears {
        .kpi-icon {
          background: var(--bg-danger-light);
          color: var(--danger);
        }
        .kpi-value {
          color: var(--danger);
        }
      }

      // 收缴率 - 默认
      &.collection-rate {
        .kpi-icon {
          background: var(--bg-info-light);
          color: var(--primary);
        }
        .kpi-value {
          color: var(--text-primary);
        }
      }
    }
  }

  // 图表区
  .chart-row {
    margin-bottom: 16px;
  }

  .chart-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;

    .chart-title {
      font-size: 15px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 12px;
      padding-left: 8px;
      border-left: 3px solid var(--primary);
    }

    .chart-canvas {
      height: 350px;
    }
  }

  .floor-chart-card {
    margin-bottom: 16px;
  }
}
</style>
