<template>
  <div class="work-order-efficiency-page" v-loading="loading">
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
          <div class="kpi-label">{{ t('report.workOrder.avgResponseMinutes') }}</div>
          <div class="kpi-value primary">{{ formatNum(reportData.avgResponseMinutes) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.avgHandlingHoursShort') }}</div>
          <div class="kpi-value">{{ formatNum(reportData.avgHandlingHours) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.responseRateShort') }}</div>
          <div class="kpi-value success">{{ formatPercent(reportData.responseRate) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.completionRate') }}</div>
          <div class="kpi-value success">{{ formatPercent(reportData.completionRate) }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.overdueCount') }}</div>
          <div class="kpi-value danger">{{ reportData.overdueCount ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.workOrder.overdueRate') }}</div>
          <div class="kpi-value" :class="getRateClass(reportData.overdueRate)">{{ formatPercent(reportData.overdueRate) }}</div>
        </div>
      </el-col>
    </el-row>
    <el-row :gutter="16" class="kpi-row" style="margin-top: 8px" v-if="reportData.avgHandlingHoursYoy != null">
      <el-col :span="24">
        <div class="kpi-card" style="padding: 8px 16px">
          <div class="kpi-label">处理时长同比</div>
          <div class="kpi-value" :class="{ success: Number(reportData.avgHandlingHoursYoy) < 0, danger: Number(reportData.avgHandlingHoursYoy) > 0 }">
            {{ reportData.avgHandlingHoursYoy != null ? (Number(reportData.avgHandlingHoursYoy) >= 0 ? '+' : '') + Number(reportData.avgHandlingHoursYoy).toFixed(1) + '%' : '--' }}
            <span style="font-size: 12px; font-weight: 400; margin-left: 4px">{{ Number(reportData.avgHandlingHoursYoy) < 0 ? '(效率提升)' : '(效率下降)' }}</span>
          </div>
        </div>
      </el-col>
    </el-row>
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24">
        <div class="chart-card wide">
          <div class="chart-title">{{ t('report.workOrder.dailyTrend') }}</div>
          <div ref="trendChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getWorkOrderEfficiency } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  avgResponseMinutes: null,
  avgHandlingHours: null,
  responseRate: null,
  completionRate: null,
  overdueCount: 0,
  overdueRate: null,
  dailyTrends: [],
  avgHandlingHoursYoy: null
})

const trendChartRef = ref(null)
const filterRef = ref(null)
let trendChart = null

function formatPercent(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1) + '%'
}

function formatNum(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1)
}

function getRateClass(val) {
  if (val == null) return ''
  if (val > 20) return 'danger'
  if (val > 10) return 'warning'
  return 'success'
}

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getWorkOrderEfficiency(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initTrendChart()
    }
  } catch (e) {
    console.error('获取工单效率数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function initTrendChart() {
  if (!trendChartRef.value) return
  if (trendChartRef.value.clientWidth === 0) { setTimeout(() => initTrendChart(), 100); return }
  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value)
  }

  const trends = reportData.value.dailyTrends || []
  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const splitLineColor = isDark ? '#1E3048' : '#F2F6FC'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  trendChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: bgColor, borderColor: bgColor, textStyle: { color: textColor } },
    legend: { data: [t('report.workOrder.colCreated'), t('report.workOrder.colCompleted')], bottom: 0, textStyle: { fontSize: 12, color: textColor } },
    grid: { left: '3%', right: '4%', bottom: '14%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: trends.map(t => t.date),
      axisLabel: { color: textColor, fontSize: 11 },
      axisLine: { lineStyle: { color: splitLineColor } }
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: textColor },
      axisLine: { lineStyle: { color: splitLineColor } },
      splitLine: { lineStyle: { color: splitLineColor } }
    },
    series: [
      {
        name: t('report.workOrder.colCreated'),
        type: 'bar',
        data: trends.map(t => t.createdCount || 0),
        itemStyle: { color: '#3B82F6' },
        barWidth: '40%'
      },
      {
        name: t('report.workOrder.colCompleted'),
        type: 'bar',
        data: trends.map(t => t.completedCount || 0),
        itemStyle: { color: '#10B981' },
        barWidth: '40%'
      }
    ]
  })
}

function handleResize() {
  trendChart?.resize()
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  fetchData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
})
</script>

<style lang="scss" scoped>
.work-order-efficiency-page { padding: 16px; }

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
  .kpi-value.danger { color: var(--danger); }
}

.chart-row { margin-bottom: 16px; }

.chart-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);

  &.wide { height: 360px; }
  .chart-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
  .chart-canvas { height: calc(100% - 30px); min-height: 280px; }
}
</style>
