<template>
  <div class="collection-alert-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      date-type="month"
      date-label="统计月份"
      month-placeholder="选择月份"
      show-building
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- 顶部统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :xs="24" :sm="12" :md="4" :lg="4">
        <div class="stat-card">
          <div class="stat-label">{{ t('report.collection.totalReceivable') }}</div>
          <div class="stat-value">{{ formatMoney(summaryData.totalReceivable) }}</div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="4" :lg="4">
        <div class="stat-card">
          <div class="stat-label">{{ t('report.collection.totalReceived') }}</div>
          <div class="stat-value success">{{ formatMoney(summaryData.totalReceived) }}</div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="4" :lg="4">
        <div class="stat-card">
          <div class="stat-label">{{ t('report.collection.overdueAmount') }}</div>
          <div class="stat-value danger">{{ formatMoney(summaryData.overdueAmount) }}</div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="4" :lg="4">
        <div class="stat-card">
          <div class="stat-label">{{ t('report.collection.overdueBillCount') }}</div>
          <div class="stat-value">{{ summaryData.overdueBillCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="4" :lg="4">
        <div class="stat-card">
          <div class="stat-label">{{ t('report.collection.avgOverdueDays') }}</div>
          <div class="stat-value">{{ summaryData.avgOverdueDays != null ? summaryData.avgOverdueDays + t('common.day') : '-' }}</div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="4" :lg="4">
        <div class="stat-card">
          <div class="stat-label">收缴率同比</div>
          <div class="stat-value" :class="{ success: summaryData.collectionRateYoy > 0, danger: summaryData.collectionRateYoy < 0 }">
            {{ summaryData.collectionRateYoy != null ? (summaryData.collectionRateYoy >= 0 ? '+' : '') + Number(summaryData.collectionRateYoy).toFixed(1) + 'pp' : '--' }}
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <!-- 左侧：逾期天数分布柱状图 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.collection.overdueDaysDistribution') }}</div>
          <div ref="barChartRef" class="chart-container"></div>
        </div>
      </el-col>
      <!-- 右侧：逾期金额占比环形图 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.collection.overdueAmountRatio') }}</div>
          <div ref="pieChartRef" class="chart-container"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 说明文字区域 -->
    <div class="description-section">
      <div class="desc-title">
        <Info :size="16" />
        <span>{{ t('report.collection.descTitle') }}</span>
      </div>
      <ul class="desc-list">
        <li>{{ t('report.collection.desc1') }}</li>
        <li>{{ t('report.collection.desc2') }}</li>
        <li>{{ t('report.collection.desc3') }}</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getCollectionAlert } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'
import { ElMessage } from 'element-plus'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()
const loading = ref(false)

// 统计数据
const summaryData = ref({
  totalReceivable: 0,
  totalReceived: 0,
  overdueAmount: 0,
  overdueBillCount: 0,
  avgOverdueDays: 0,
  collectionRateYoy: null
})

// 图表数据
const overdueDistribution = ref([])
const normalAmount = ref(0)
const overdueAmountTotal = ref(0)

// 图表DOM引用
const barChartRef = ref(null)
const pieChartRef = ref(null)
const filterRef = ref(null)

// 图表实例
let barChart = null
let pieChart = null

// 格式化金额（千分位）
function formatMoney(value) {
  if (value == null) return '-'
  return Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + t('common.yuan')
}

// 千分位格式化（不带单位，用于 tooltip）
function formatMoneyPlain(value) {
  if (value == null) return '-'
  return Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// 初始化柱状图（逾期天数分布）
function initBarChart() {
  if (!barChartRef.value) return
  // Check DOM has proper dimensions
  if (barChartRef.value.clientWidth === 0 || barChartRef.value.clientHeight === 0) {
    setTimeout(() => initBarChart(), 100)
    return
  }

  if (barChart) barChart.dispose()
  barChart = echarts.init(barChartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const axisTextColor = isDark ? '#94A3B8' : '#606266'
  const labelColor = isDark ? '#CBD5E1' : '#303133'

  const categories = [
    t('report.collection.days1to30'),
    t('report.collection.days31to60'),
    t('report.collection.days61to90'),
    t('report.collection.daysOver90')
  ]

  const colors = ['#E6A23C', '#F56C6C', '#C45656', '#891515']

  const data = overdueDistribution.value.length
    ? overdueDistribution.value
    : [
        { count: 0, amount: 0 },
        { count: 0, amount: 0 },
        { count: 0, amount: 0 },
        { count: 0, amount: 0 }
      ]

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter(params) {
        const idx = params[0].dataIndex
        const item = data[idx]
        return `${params[0].name}<br/>
          ${t('report.collection.billCount')}: <b>${item.count}</b><br/>
          ${t('report.collection.overdueAmount')}: <b>${formatMoneyPlain(item.amount)}</b> ${t('common.yuan')}`
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '10%',
      top: '12%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: categories,
      axisLabel: {
        fontSize: 12,
        color: axisTextColor
      },
      axisTick: { show: false },
      axisLine: { lineStyle: { color: isDark ? '#1E3048' : '#DCDFE6' } }
    },
    yAxis: {
      type: 'value',
      name: t('report.collection.billCount'),
      nameTextStyle: { fontSize: 12, color: axisTextColor },
      axisLabel: {
        fontSize: 12,
        color: axisTextColor
      },
      splitLine: { lineStyle: { type: 'dashed', color: isDark ? '#1E3048' : '#E4E7ED' } }
    },
    series: [
      {
        type: 'bar',
        barWidth: '50%',
        data: data.map((item, idx) => ({
          value: item.count,
          itemStyle: {
            color: colors[idx],
            borderRadius: [4, 4, 0, 0]
          }
        })),
        label: {
          show: true,
          position: 'top',
          fontSize: 11,
          color: labelColor,
          formatter(params) {
            const idx = params.dataIndex
            const item = data[idx]
            return `${item.count}${t('report.collection.unitBill')}\n${formatMoneyPlain(item.amount)}${t('common.yuan')}`
          }
        }
      }
    ]
  }

  barChart.setOption(option)
}

// 初始化环形图（逾期金额占比）
function initPieChart() {
  if (!pieChartRef.value) return
  // Check DOM has proper dimensions
  if (pieChartRef.value.clientWidth === 0 || pieChartRef.value.clientHeight === 0) {
    setTimeout(() => initPieChart(), 100)
    return
  }

  if (pieChart) pieChart.dispose()
  pieChart = echarts.init(pieChartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const labelColor = isDark ? '#CBD5E1' : '#303133'

  const normal = normalAmount.value || 0
  const overdue = overdueAmountTotal.value || 0

  const option = {
    tooltip: {
      trigger: 'item',
      formatter(params) {
        return `${params.name}: <b>${formatMoneyPlain(params.value)}</b> ${t('common.yuan')} (${params.percent}%)`
      }
    },
    legend: {
      orient: 'horizontal',
      bottom: 10,
      itemWidth: 14,
      itemHeight: 14,
      textStyle: { fontSize: 13, color: isDark ? '#94A3B8' : '#606266' }
    },
    series: [
      {
        type: 'pie',
        radius: ['50%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        label: {
          show: true,
          formatter: '{b}\n{d}%',
          fontSize: 12,
          color: labelColor
        },
        labelLine: {
          show: true,
          length: 15,
          length2: 10,
          lineStyle: { color: isDark ? '#1E3048' : '#DCDFE6' }
        },
        data: [
          {
            name: t('report.collection.normalAmount'),
            value: normal,
            itemStyle: { color: '#67C23A' }
          },
          {
            name: t('report.collection.overdueAmount'),
            value: overdue,
            itemStyle: { color: '#F56C6C' }
          }
        ]
      }
    ]
  }

  pieChart.setOption(option)
}

// 更新柱状图数据
function updateBarChart() {
  if (!barChart) return

  const categories = [
    t('report.collection.days1to30'),
    t('report.collection.days31to60'),
    t('report.collection.days61to90'),
    t('report.collection.daysOver90')
  ]

  const colors = ['#E6A23C', '#F56C6C', '#C45656', '#891515']

  const data = overdueDistribution.value.length
    ? overdueDistribution.value
    : [
        { count: 0, amount: 0 },
        { count: 0, amount: 0 },
        { count: 0, amount: 0 },
        { count: 0, amount: 0 }
      ]

  barChart.setOption({
    tooltip: {
      formatter(params) {
        const idx = params[0].dataIndex
        const item = data[idx]
        return `${params[0].name}<br/>
          ${t('report.collection.billCount')}: <b>${item.count}</b><br/>
          ${t('report.collection.overdueAmount')}: <b>${formatMoneyPlain(item.amount)}</b> ${t('common.yuan')}`
      }
    },
    xAxis: { data: categories },
    series: [{
      data: data.map((item, idx) => ({
        value: item.count,
        itemStyle: {
          color: colors[idx],
          borderRadius: [4, 4, 0, 0]
        }
      })),
      label: {
        formatter(params) {
          const idx = params.dataIndex
          const item = data[idx]
          return `${item.count}${t('report.collection.unitBill')}\n${formatMoneyPlain(item.amount)}${t('common.yuan')}`
        }
      }
    }]
  })
}

// 更新环形图数据
function updatePieChart() {
  if (!pieChart) return

  pieChart.setOption({
    series: [{
      data: [
        {
          name: t('report.collection.normalAmount'),
          value: normalAmount.value || 0,
          itemStyle: { color: '#67C23A' }
        },
        {
          name: t('report.collection.overdueAmount'),
          value: overdueAmountTotal.value || 0,
          itemStyle: { color: '#F56C6C' }
        }
      ]
    }]
  })
}

// 加载数据
async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getCollectionAlert(params)
    const data = res.data || res

    // 摘要数据 — backend: overdueCount (not overdueBillCount)
    summaryData.value = {
      totalReceivable: data.totalReceivable ?? 0,
      totalReceived: data.totalReceived ?? 0,
      overdueAmount: data.overdueAmount ?? 0,
      overdueBillCount: data.overdueCount ?? 0,
      avgOverdueDays: data.avgOverdueDays ?? 0,
      collectionRateYoy: data.collectionRateYoy ?? null
    }

    // 逾期天数分布 — backend: overdueBuckets (not overdueDistribution)
    overdueDistribution.value = data.overdueBuckets || []

    // 环形图数据
    normalAmount.value = (data.totalReceivable ?? 0) - (data.overdueAmount ?? 0)
    overdueAmountTotal.value = data.overdueAmount ?? 0

    // 更新图表
    nextTick(() => {
      updateBarChart()
      updatePieChart()
    })
  } catch (e) {
    console.error('Failed to load collection alert data:', e)
  } finally {
    loading.value = false
  }
}

// 筛选
const handleSearch = (params) => { fetchData(params) }

// 导出 Excel
function handleExport() {
  const data = overdueDistribution.value
  if (!data || data.length === 0) {
    ElMessage.warning('暂无数据可导出')
    return
  }
  const columns = [
    { key: 'range', title: '逾期区间' },
    { key: 'count', title: '账单数' },
    { key: 'amount', title: '逾期金额' }
  ]
  exportToExcel(data, columns, '催收预警报表')
  ElMessage.success('导出成功')
}

// 窗口 resize
function handleResize() {
  barChart?.resize()
  pieChart?.resize()
}

onMounted(() => {
  nextTick(() => {
    initBarChart()
    initPieChart()
  })
  window.addEventListener('resize', handleResize)
  fetchData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  barChart?.dispose()
  pieChart?.dispose()
  barChart = null
  pieChart = null
})
</script>

<style scoped lang="scss">
.collection-alert-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: calc(100vh - 120px);
}

/* 统计卡片 */
.stat-cards {
  margin-bottom: 16px;

  .stat-card {
    background: var(--bg-card);
    border-radius: 8px;
    padding: 16px 20px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
    text-align: center;
    height: 90px;
    display: flex;
    flex-direction: column;
    justify-content: center;

    .stat-label {
      font-size: 13px;
      color: var(--text-secondary);
      margin-bottom: 8px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .stat-value {
      font-size: 22px;
      font-weight: 700;
      color: var(--text-primary);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;

      &.success {
        color: var(--success);
      }

      &.danger {
        color: var(--danger);
      }
    }
  }
}

/* 图表区域 */
.chart-row {
  margin-bottom: 16px;

  .chart-card {
    background: var(--bg-card);
    border-radius: 8px;
    padding: 16px 20px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);

    .chart-title {
      font-size: 15px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 12px;
      padding-bottom: 10px;
      border-bottom: 1px solid var(--border-base);
    }

    .chart-container {
      height: 350px;
    }
  }
}

/* 说明文字 */
.description-section {
  background: var(--bg-card);
  border-radius: 8px;
  padding: 16px 20px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);

  .desc-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 10px;
  }

  .desc-list {
    margin: 0;
    padding-left: 20px;
    color: var(--text-regular);
    font-size: 13px;
    line-height: 2;

    li {
      list-style-type: disc;
    }
  }
}

/* 响应式：小屏幕下卡片间距 */
@media (max-width: 768px) {
  .stat-cards .el-col {
    margin-bottom: 8px;
  }

  .chart-row .el-col {
    margin-bottom: 16px;
  }
}
</style>
