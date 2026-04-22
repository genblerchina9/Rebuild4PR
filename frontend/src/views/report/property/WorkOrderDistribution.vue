<template>
  <div class="work-order-distribution-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      date-type="daterange"
      date-label="创建日期"
      @search="handleSearch"
    />

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.workOrder.byPriority') }}</div>
          <div ref="priorityChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.workOrder.byOrderType') }}</div>
          <div ref="typeChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.workOrder.bySource') }}</div>
          <div ref="sourceChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 楼栋分布 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.workOrder.byBuilding') }}</div>
          <div ref="buildingChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.workOrder.byStatus') }}</div>
          <div ref="statusChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getWorkOrderDistribution } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  byPriority: [],
  byOrderType: [],
  bySource: [],
  byBuilding: [],
  byStatus: []
})

const priorityChartRef = ref(null)
const typeChartRef = ref(null)
const sourceChartRef = ref(null)
const buildingChartRef = ref(null)
const statusChartRef = ref(null)
let priorityChart = null
let typeChart = null
let sourceChart = null
let buildingChart = null
let statusChart = null

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getWorkOrderDistribution(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initCharts()
    }
  } catch (e) {
    console.error('获取工单分布数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function getChartColors(isDark) {
  return {
    textColor: isDark ? '#E2E8F0' : '#374151',
    splitLineColor: isDark ? '#1E3048' : '#F2F6FC',
    bgColor: isDark ? '#1E293B' : '#FFFFFF'
  }
}

function makeBarOption(chart, data, colors, isDark) {
  if (!chart) return
  const { textColor, splitLineColor } = getChartColors(isDark)
  chart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: isDark ? '#1E293B' : '#FFFFFF', borderColor: isDark ? '#1E293B' : '#FFFFFF', textStyle: { color: textColor } },
    grid: { left: '3%', right: '4%', bottom: '10%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: data.map(d => d.name), axisLabel: { color: textColor, fontSize: 11 }, axisLine: { lineStyle: { color: splitLineColor } } },
    yAxis: { type: 'value', axisLabel: { color: textColor }, axisLine: { lineStyle: { color: splitLineColor } }, splitLine: { lineStyle: { color: splitLineColor } } },
    series: [{ type: 'bar', data: data.map((d, i) => ({ value: d.count, itemStyle: { color: colors[i % colors.length] } })), label: { show: true, position: 'top', formatter: '{c}', fontSize: 11, color: textColor } }]
  })
}

function makePieOption(chart, data, colors, isDark) {
  if (!chart) return
  const { textColor, bgColor } = getChartColors(isDark)
  chart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)', backgroundColor: bgColor, borderColor: bgColor, textStyle: { color: textColor } },
    legend: { orient: 'vertical', right: 10, top: 'center', textStyle: { color: textColor, fontSize: 11 }, itemWidth: 12, itemHeight: 12 },
    color: colors,
    series: [{
      type: 'pie', radius: ['40%', '70%'], center: ['35%', '50%'],
      itemStyle: { borderRadius: 4, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 1 },
      label: { show: false },
      emphasis: { label: { show: true, fontWeight: 'bold', fontSize: 13 } },
      data: data.map(d => ({ name: d.name, value: d.count || 0 }))
    }]
  })
}

function initCharts() {
  // 延迟创建 ECharts 实例，只在 DOM 宽高有效时 init
  if (!priorityChart && priorityChartRef.value?.clientWidth > 0) priorityChart = echarts.init(priorityChartRef.value)
  if (!typeChart && typeChartRef.value?.clientWidth > 0) typeChart = echarts.init(typeChartRef.value)
  if (!sourceChart && sourceChartRef.value?.clientWidth > 0) sourceChart = echarts.init(sourceChartRef.value)
  if (!buildingChart && buildingChartRef.value?.clientWidth > 0) buildingChart = echarts.init(buildingChartRef.value)
  if (!statusChart && statusChartRef.value?.clientWidth > 0) statusChart = echarts.init(statusChartRef.value)

  // 如果所有图表都还没 DOM 宽高，延迟重试
  if (!priorityChart && !typeChart && !sourceChart && !buildingChart && !statusChart) {
    setTimeout(() => initCharts(), 100)
    return
  }

  const isDark = document.documentElement.classList.contains('dark')
  const priorityColors = ['#EF4444', '#F59E0B', '#3B82F6', '#10B981']
  makeBarOption(priorityChart, reportData.value.byPriority || [], priorityColors, isDark)
  makePieOption(typeChart, reportData.value.byOrderType || [], ['#5470C6', '#91CC75', '#FAC858', '#EE6666'], isDark)
  makePieOption(sourceChart, reportData.value.bySource || [], ['#73C0DE', '#FAC858', '#EE6666'], isDark)
  makeBarOption(buildingChart, reportData.value.byBuilding || [], ['#3B82F6', '#6366F1', '#8B5CF6', '#A78BFA'], isDark)
  makePieOption(statusChart, reportData.value.byStatus || [], ['#F59E0B', '#3B82F6', '#6366F1', '#10B981', '#6B7280', '#EF4444'], isDark)
}

function handleResize() {
  [priorityChart, typeChart, sourceChart, buildingChart, statusChart].forEach(c => c?.resize())
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  fetchData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  ;[priorityChart, typeChart, sourceChart, buildingChart, statusChart].forEach(c => c?.dispose())
})
</script>

<style lang="scss" scoped>
.work-order-distribution-page { padding: 16px; }

.chart-row { margin-bottom: 16px; }

.chart-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);
  height: 320px;

  .chart-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
  .chart-canvas { height: calc(100% - 30px); min-height: 240px; }
}
</style>
