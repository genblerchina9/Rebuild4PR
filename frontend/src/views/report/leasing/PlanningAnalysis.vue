<template>
  <div class="planning-analysis-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      show-floor
      show-export
      @search="handleSearch"
      @export="handleExport"
    >
      <template #extra>
        <el-form-item :label="t('report.planningAnalysis.year')">
          <el-select v-model="yearValue" :placeholder="t('report.planningAnalysis.year')" style="width: 120px" clearable :teleported="false">
            <el-option v-for="y in yearOptions" :key="y" :label="y" :value="y" />
          </el-select>
        </el-form-item>
      </template>
    </ReportFilter>

    <!-- KPI 卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :xs="12" :sm="8" :md="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.planningAnalysis.totalShops') }}</div>
          <div class="kpi-value">{{ kpi.totalShops ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="8" :md="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.planningAnalysis.completionRate') }}</div>
          <div class="kpi-value primary">{{ formatPercent(kpi.completionRate) }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="8" :md="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.planningAnalysis.coverageRate') }}</div>
          <div class="kpi-value success">{{ formatPercent(kpi.coverageRate) }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="8" :md="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.planningAnalysis.primaryPlacementRate') }}</div>
          <div class="kpi-value primary">{{ formatPercent(kpi.primaryPlacementRate) }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="8" :md="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.planningAnalysis.avgDeviation') }}</div>
          <div class="kpi-value" :class="deviationClass">{{ formatPercent(kpi.avgDeviation) }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="8" :md="4">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.planningAnalysis.placedCount') }}</div>
          <div class="kpi-value">{{ kpi.placedCount ?? '-' }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <!-- 业态规划vs实际对比 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.planningAnalysis.comparisonChart') }}</div>
          <div ref="comparisonChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- 楼层业态面积分布 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.planningAnalysis.stackedChart') }}</div>
          <div ref="stackedChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>
    <el-row :gutter="16" class="chart-row">
      <!-- 品牌落位状态分布 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.planningAnalysis.placementPie') }}</div>
          <div ref="placementPieRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- 品牌等级分布 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.planningAnalysis.brandLevelChart') }}</div>
          <div ref="brandLevelRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 明细表格 -->
    <div class="table-card">
      <div class="section-title">{{ t('report.planningAnalysis.title') }}</div>
      <el-table :data="reportData.tableData || []" size="small" stripe max-height="480">
        <el-table-column prop="floorName" :label="t('report.planningAnalysis.colFloor')" min-width="120" show-overflow-tooltip />
        <el-table-column prop="businessTypeName" :label="t('report.planningAnalysis.colBusinessType')" min-width="110">
          <template #default="{ row }">
            <span class="biz-dot" :style="{ background: row.businessTypeColor || '#5470C6' }"></span>
            {{ row.businessTypeName }}
          </template>
        </el-table-column>
        <el-table-column prop="targetCount" :label="t('report.planningAnalysis.colTargetCount')" align="center" width="100" />
        <el-table-column prop="actualCount" :label="t('report.planningAnalysis.colActualCount')" align="center" width="100" />
        <el-table-column prop="completionRate" :label="t('report.planningAnalysis.colCompletionRate')" align="center" width="100">
          <template #default="{ row }">
            <span :class="rateClass(row.completionRate)">{{ formatPercent(row.completionRate) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="targetArea" :label="t('report.planningAnalysis.colTargetArea')" align="right" width="120">
          <template #default="{ row }">{{ formatNum(row.targetArea) }}</template>
        </el-table-column>
        <el-table-column prop="actualArea" :label="t('report.planningAnalysis.colActualArea')" align="right" width="120">
          <template #default="{ row }">{{ formatNum(row.actualArea) }}</template>
        </el-table-column>
        <el-table-column prop="areaAchieveRate" :label="t('report.planningAnalysis.colAreaAchieveRate')" align="center" width="110">
          <template #default="{ row }">
            <span :class="rateClass(row.areaAchieveRate)">{{ formatPercent(row.areaAchieveRate) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="deviation" :label="t('report.planningAnalysis.colDeviation')" align="center" width="110">
          <template #default="{ row }">
            <span :class="deviationTextClass(row.deviation)">{{ formatDeviation(row.deviation) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" :label="t('report.planningAnalysis.colStatus')" align="center" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="light">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getPlanningAnalysis } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({})
const yearValue = ref(new Date().getFullYear())

const yearOptions = computed(() => {
  const current = new Date().getFullYear()
  const list = []
  for (let y = current + 1; y >= current - 3; y--) list.push(y)
  return list
})

const kpi = computed(() => reportData.value.kpi || {})

const deviationClass = computed(() => {
  const v = kpi.value.avgDeviation
  if (v == null) return ''
  const n = Number(v)
  if (n <= 5) return 'success'
  if (n <= 15) return 'warning'
  return 'danger'
})

// Chart refs
const comparisonChartRef = ref(null)
const stackedChartRef = ref(null)
const placementPieRef = ref(null)
const brandLevelRef = ref(null)
let comparisonChart = null
let stackedChart = null
let placementPie = null
let brandLevelChart = null

// Formatters
function formatPercent(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1) + '%'
}
function formatNum(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
function formatDeviation(val) {
  if (val == null) return '--'
  const n = Number(val)
  return (n > 0 ? '+' : '') + n.toFixed(1) + '%'
}

// Condition classes
function rateClass(val) {
  if (val == null) return ''
  const n = Number(val)
  if (n >= 90) return 'text-success'
  if (n >= 70) return 'text-warning'
  return 'text-danger'
}
function deviationTextClass(val) {
  if (val == null) return ''
  const abs = Math.abs(Number(val))
  if (abs <= 5) return 'text-success'
  if (abs <= 15) return 'text-warning'
  return 'text-danger'
}
function statusTagType(status) {
  if (status === 'ON_TRACK') return 'success'
  if (status === 'OFF_TRACK') return 'warning'
  return 'danger'
}
function statusLabel(status) {
  if (status === 'ON_TRACK') return t('report.planningAnalysis.statusOnTrack')
  if (status === 'OFF_TRACK') return t('report.planningAnalysis.statusOffTrack')
  return t('report.planningAnalysis.statusCritical')
}

// Fetch data
async function fetchData(params = {}) {
  loading.value = true
  try {
    const reqParams = { ...params }
    if (yearValue.value) reqParams.year = yearValue.value
    const res = await getPlanningAnalysis(reqParams)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initComparisonChart()
      initStackedChart()
      initPlacementPie()
      initBrandLevelChart()
    }
  } catch (e) {
    console.error('获取业态规划及落位分析数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function handleExport() {
  // TODO: export to Excel
}

// ==================== Charts ====================

function getTheme() {
  const style = getComputedStyle(document.documentElement)
  const textColor = style.getPropertyValue('--text-primary').trim()
  const bgColor = style.getPropertyValue('--bg-card').trim()
  const splitLine = style.getPropertyValue('--border-light').trim()
  const borderColor = style.getPropertyValue('--border-base').trim()
  return {
    isDark: document.documentElement.classList.contains('dark'),
    textColor,
    bgColor,
    splitLine,
    borderColor,
    tooltip: { backgroundColor: bgColor, borderColor, textStyle: { color: textColor } },
    legend: { textStyle: { color: textColor, fontSize: 10 }, bottom: 0, type: 'scroll' },
    xAxis: { axisLabel: { color: textColor, fontSize: 11 }, axisLine: { lineStyle: { color: borderColor } } },
    yAxis: { nameTextStyle: { color: textColor }, axisLabel: { color: textColor }, splitLine: { lineStyle: { color: splitLine } }, axisLine: { lineStyle: { color: borderColor } } }
  }
}

function initComparisonChart() {
  if (!comparisonChartRef.value) return
  if (comparisonChartRef.value.clientWidth === 0) { setTimeout(() => initComparisonChart(), 100); return }
  if (comparisonChart) comparisonChart.dispose()
  comparisonChart = echarts.init(comparisonChartRef.value)

  const theme = getTheme()
  const data = reportData.value.floorBizComparison || []
  const floors = data.map(d => d.floorName)
  // Collect unique biz types across all floors
  const bizTypes = new Set()
  data.forEach(f => (f.items || []).forEach(i => bizTypes.add(i.businessTypeName)))

  // Build series: for each biz type, planned and actual
  const colors = ['#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE', '#AB9DF2']
  const series = []
  let colorIdx = 0
  bizTypes.forEach(biz => {
    const plannedData = floors.map(fn => {
      const floor = data.find(d => d.floorName === fn)
      const item = (floor?.items || []).find(i => i.businessTypeName === biz)
      return item?.targetRatio ?? 0
    })
    const actualData = floors.map(fn => {
      const floor = data.find(d => d.floorName === fn)
      const item = (floor?.items || []).find(i => i.businessTypeName === biz)
      return item?.actualRatio ?? 0
    })
    const c = colors[colorIdx % colors.length]
    series.push(
      { name: biz + '(' + t('report.planningAnalysis.planned') + ')', type: 'bar', data: plannedData, itemStyle: { color: c, opacity: 0.6 }, barGap: '10%' },
      { name: biz + '(' + t('report.planningAnalysis.actual') + ')', type: 'bar', data: actualData, itemStyle: { color: c } }
    )
    colorIdx++
  })

  comparisonChart.setOption({
    tooltip: { trigger: 'axis', ...theme.tooltip },
    legend: { ...theme.legend },
    grid: { left: '3%', right: '4%', bottom: '15%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: floors, ...theme.xAxis },
    yAxis: { type: 'value', name: '%', ...theme.yAxis },
    series
  })
}

function initStackedChart() {
  if (!stackedChartRef.value) return
  if (stackedChartRef.value.clientWidth === 0) { setTimeout(() => initStackedChart(), 100); return }
  if (stackedChart) stackedChart.dispose()
  stackedChart = echarts.init(stackedChartRef.value)

  const theme = getTheme()
  const stacked = reportData.value.floorBizStacked || {}
  const floors = stacked.floors || []
  const planned = stacked.planned || []
  const actual = stacked.actual || []

  const colors = ['#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE', '#AB9DF2']
  const series = []
  planned.forEach((s, i) => {
    series.push({
      name: s.businessType + '(' + t('report.planningAnalysis.planned') + ')',
      type: 'bar', stack: 'planned', data: s.data || [],
      itemStyle: { color: colors[i % colors.length], opacity: 0.5 },
      emphasis: { focus: 'series' }
    })
  })
  actual.forEach((s, i) => {
    series.push({
      name: s.businessType + '(' + t('report.planningAnalysis.actual') + ')',
      type: 'bar', stack: 'actual', data: s.data || [],
      itemStyle: { color: colors[i % colors.length] },
      emphasis: { focus: 'series' }
    })
  })

  stackedChart.setOption({
    tooltip: { trigger: 'axis', ...theme.tooltip },
    legend: { ...theme.legend },
    grid: { left: '3%', right: '4%', bottom: '15%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: floors, ...theme.xAxis },
    yAxis: { type: 'value', name: 'm\u00B2', ...theme.yAxis },
    series
  })
}

function initPlacementPie() {
  if (!placementPieRef.value) return
  if (placementPieRef.value.clientWidth === 0) { setTimeout(() => initPlacementPie(), 100); return }
  if (placementPie) placementPie.dispose()
  placementPie = echarts.init(placementPieRef.value)

  const theme = getTheme()
  const data = (reportData.value.placementStatusDistribution || []).map(d => ({
    name: d.statusName || d.status,
    value: d.count || 0
  }))

  placementPie.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)', ...theme.tooltip },
    legend: { orient: 'vertical', right: 10, top: 'center', textStyle: { color: theme.textColor, fontSize: 11 } },
    color: ['#67C23A', '#409EFF', '#E6A23C', '#F56C6C'],
    series: [{
      type: 'pie', radius: ['40%', '70%'], center: ['35%', '50%'],
      itemStyle: { borderRadius: 4, borderColor: theme.bgColor, borderWidth: 1 },
      label: { show: false },
      emphasis: { label: { show: true, fontWeight: 'bold', fontSize: 13, color: theme.textColor } },
      data
    }]
  })
}

function initBrandLevelChart() {
  if (!brandLevelRef.value) return
  if (brandLevelRef.value.clientWidth === 0) { setTimeout(() => initBrandLevelChart(), 100); return }
  if (brandLevelChart) brandLevelChart.dispose()
  brandLevelChart = echarts.init(brandLevelRef.value)

  const theme = getTheme()
  const data = (reportData.value.brandLevelDistribution || []).map(d => ({
    name: d.levelName || d.level,
    value: d.count || 0
  }))

  brandLevelChart.setOption({
    tooltip: { trigger: 'axis', ...theme.tooltip },
    grid: { left: '3%', right: '4%', bottom: '10%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: data.map(d => d.name),
      ...theme.xAxis
    },
    yAxis: { type: 'value', ...theme.yAxis },
    color: ['#EE6666', '#FAC858', '#91CC75'],
    series: [{
      type: 'bar', data, barWidth: '45%',
      itemStyle: { borderRadius: [4, 4, 0, 0] },
      label: { show: true, position: 'top', formatter: '{c}', fontSize: 10, color: theme.textColor }
    }]
  })
}

function handleResize() {
  comparisonChart?.resize()
  stackedChart?.resize()
  placementPie?.resize()
  brandLevelChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  comparisonChart?.dispose()
  stackedChart?.dispose()
  placementPie?.dispose()
  brandLevelChart?.dispose()
})
</script>

<style lang="scss" scoped>
.planning-analysis-page {
  padding: 16px;
}

.kpi-row { margin-bottom: 16px; }

.kpi-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  text-align: center;
  box-shadow: var(--shadow-sm);

  .kpi-label { font-size: 13px; color: var(--text-secondary); margin-bottom: 8px; }
  .kpi-value { font-size: 24px; font-weight: 600; color: var(--text-primary); }
  .kpi-value.primary { color: var(--primary-light); }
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
  height: 340px;

  .chart-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
  .chart-canvas { height: calc(100% - 30px); min-height: 260px; }
}

.table-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);

  .section-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
}

.biz-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 6px;
  vertical-align: middle;
}

.text-success { color: var(--success); font-weight: 600; }
.text-warning { color: var(--warning); font-weight: 600; }
.text-danger { color: var(--danger); font-weight: 600; }
</style>
