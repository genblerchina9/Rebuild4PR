<template>
  <div class="advertising-analysis-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
    />

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.advertising.byType') }}</div>
          <div ref="typeChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.advertising.byDisplayType') }}</div>
          <div ref="displayChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.advertising.byBuilding') }}</div>
          <div ref="buildingChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.advertising.byFloor') }}</div>
          <div ref="floorChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- TOP榜 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24">
        <div class="table-card">
          <div class="section-title">{{ t('report.advertising.topByRent') }}</div>
          <el-table :data="reportData.topByRent" size="small" stripe max-height="400">
            <el-table-column prop="advertisingCode" :label="t('report.advertising.colRank')" width="100" align="center">
              <template #default="{ $index }">{{ $index + 1 }}</template>
            </el-table-column>
            <el-table-column prop="advertisingName" :label="t('report.advertising.colName')" min-width="140" show-overflow-tooltip />
            <el-table-column prop="buildingName" :label="t('report.advertising.colBuilding')" width="100" show-overflow-tooltip />
            <el-table-column prop="floorName" :label="t('report.advertising.colFloor')" width="80" show-overflow-tooltip />
            <el-table-column prop="advertisingTypeName" :label="t('report.advertising.byType')" width="100" align="center" />
            <el-table-column prop="displayTypeName" :label="t('report.advertising.byDisplayType')" width="100" align="center" />
            <el-table-column prop="area" :label="t('report.advertising.colArea')" width="100" align="right">
              <template #default="{ row }">{{ row.area ? Number(row.area).toFixed(1) : '--' }} m²</template>
            </el-table-column>
            <el-table-column prop="monthlyFee" :label="t('report.advertising.colMonthlyRent')" width="120" align="right">
              <template #default="{ row }">{{ row.monthlyFee ? '¥' + Number(row.monthlyFee).toFixed(2) : '--' }}</template>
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
import { getAdvertisingAnalysis } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  byAdvertisingType: [],
  byDisplayType: [],
  byBuilding: [],
  byFloor: [],
  topByRent: []
})

const typeChartRef = ref(null)
const displayChartRef = ref(null)
const buildingChartRef = ref(null)
const floorChartRef = ref(null)
let typeChart = null
let displayChart = null
let buildingChart = null
let floorChart = null

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getAdvertisingAnalysis(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initCharts()
    }
  } catch (e) {
    console.error('获取广告位分析数据失败', e)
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

function makePieOption(chart, data, colors, isDark) {
  if (!chart) return
  const { textColor, bgColor } = getChartColors(isDark)
  chart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)', backgroundColor: bgColor, borderColor: bgColor, textStyle: { color: textColor } },
    legend: { orient: 'vertical', right: 10, top: 'center', textStyle: { color: textColor, fontSize: 11 }, itemWidth: 12, itemHeight: 12 },
    color: colors,
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['35%', '50%'],
      itemStyle: { borderRadius: 4, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 1 },
      label: { show: false },
      emphasis: { label: { show: true, fontWeight: 'bold', fontSize: 12 } },
      data: data.map(d => ({ name: d.name, value: d.count || 0 }))
    }]
  })
}

function makeBarOption(chart, data, colors, isDark) {
  if (!chart) return
  const { textColor, splitLineColor } = getChartColors(isDark)
  chart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: isDark ? '#1E293B' : '#FFFFFF', borderColor: isDark ? '#1E293B' : '#FFFFFF', textStyle: { color: textColor } },
    grid: { left: '3%', right: '4%', bottom: '10%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: data.map(d => d.name), axisLabel: { color: textColor, fontSize: 11, rotate: 0 }, axisLine: { lineStyle: { color: splitLineColor } } },
    yAxis: { type: 'value', axisLabel: { color: textColor }, axisLine: { lineStyle: { color: splitLineColor } }, splitLine: { lineStyle: { color: splitLineColor } } },
    series: [{
      type: 'bar',
      data: data.map((d, i) => ({ value: d.count, itemStyle: { color: colors[i % colors.length] } })),
      label: { show: true, position: 'top', formatter: '{c}', fontSize: 11, color: textColor },
      barWidth: '50%'
    }]
  })
}

function initCharts() {
  // 延迟创建 ECharts 实例，只在 DOM 宽高有效时 init
  if (!typeChart && typeChartRef.value?.clientWidth > 0) typeChart = echarts.init(typeChartRef.value)
  if (!displayChart && displayChartRef.value?.clientWidth > 0) displayChart = echarts.init(displayChartRef.value)
  if (!buildingChart && buildingChartRef.value?.clientWidth > 0) buildingChart = echarts.init(buildingChartRef.value)
  if (!floorChart && floorChartRef.value?.clientWidth > 0) floorChart = echarts.init(floorChartRef.value)

  // 如果所有图表都还没 DOM 宽高，延迟重试
  if (!typeChart && !displayChart && !buildingChart && !floorChart) {
    setTimeout(() => initCharts(), 100)
    return
  }

  const isDark = document.documentElement.classList.contains('dark')
  const typeColors = ['#3B82F6', '#10B981', '#F59E0B', '#8B5CF6']
  const displayColors = ['#5470C6', '#91CC75', '#FAC858']
  const buildingColors = ['#3B82F6', '#6366F1', '#8B5CF6', '#A78BFA', '#C4B5FD']
  const floorColors = ['#3B82F6', '#6366F1', '#8B5CF6', '#A78BFA', '#C4B5FD']

  makePieOption(typeChart, reportData.value.byAdvertisingType || [], typeColors, isDark)
  makePieOption(displayChart, reportData.value.byDisplayType || [], displayColors, isDark)
  makeBarOption(buildingChart, reportData.value.byBuilding || [], buildingColors, isDark)
  makeBarOption(floorChart, reportData.value.byFloor || [], floorColors, isDark)
}

function handleResize() {
  [typeChart, displayChart, buildingChart, floorChart].forEach(c => c?.resize())
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  fetchData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  ;[typeChart, displayChart, buildingChart, floorChart].forEach(c => c?.dispose())
})
</script>

<style lang="scss" scoped>
.advertising-analysis-page { padding: 16px; }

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

.table-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);

  .section-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
}
</style>
