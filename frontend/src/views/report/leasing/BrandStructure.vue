<template>
  <div class="brand-structure-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
    />

    <!-- KPI 卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.brandStructure.totalContracts') }}</div>
          <div class="kpi-value">{{ reportData.totalContracts ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.brandStructure.totalShops') }}</div>
          <div class="kpi-value">{{ reportData.totalShops ?? '-' }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.brandStructure.totalArea') }}</div>
          <div class="kpi-value">{{ formatNum(reportData.totalArea) }} m²</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.leaseRate.overallLeaseRate') }}</div>
          <div class="kpi-value primary">{{ formatPercent(totalLeaseRate) }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <!-- 业态面积分布环形图 -->
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.brandStructure.bizAreaDistribution') }}</div>
          <div ref="bizPieChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- 品牌等级分布 -->
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.brandStructure.brandGradeDistribution') }}</div>
          <div ref="gradeChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- 品牌类型分布 -->
      <el-col :xs="24" :lg="8">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.brandStructure.brandTypeDistribution') }}</div>
          <div ref="typeChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 业态分布表格 -->
    <div class="table-card">
      <div class="section-title">{{ t('report.brandStructure.bizAreaDistribution') }}</div>
      <el-table :data="reportData.businessTypeAreas" size="small" stripe max-height="320">
        <el-table-column prop="businessType" :label="t('report.brandStructure.colBusinessType')" min-width="120" show-overflow-tooltip />
        <el-table-column prop="contractCount" :label="t('report.brandStructure.colContractCount')" align="center" width="100" />
        <el-table-column prop="area" :label="t('report.brandStructure.colArea')" align="right" width="120">
          <template #default="{ row }">{{ formatNum(row.area) }}</template>
        </el-table-column>
        <el-table-column prop="areaRatio" :label="t('report.brandStructure.colAreaRatio')" align="center" width="100">
          <template #default="{ row }">{{ formatPercent(row.areaRatio) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getBrandStructure } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  businessTypeAreas: [],
  brandGrades: [],
  brandTypes: [],
  totalContracts: 0,
  totalArea: 0,
  totalShops: 0
})

const bizPieChartRef = ref(null)
const gradeChartRef = ref(null)
const typeChartRef = ref(null)
let bizPieChart = null
let gradeChart = null
let typeChart = null

const totalLeaseRate = computed(() => {
  const areas = reportData.value.businessTypeAreas || []
  const total = areas.reduce((sum, a) => sum + (a.area || 0), 0)
  return 0 // 暂不计算
})

function formatPercent(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1) + '%'
}

function formatNum(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getBrandStructure(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initBizPieChart()
      initGradeChart()
      initTypeChart()
    }
  } catch (e) {
    console.error('获取品牌与业态结构数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function initBizPieChart() {
  if (!bizPieChartRef.value) return
  if (bizPieChartRef.value.clientWidth === 0) { setTimeout(() => initBizPieChart(), 100); return }
  if (bizPieChart) bizPieChart.dispose()
  bizPieChart = echarts.init(bizPieChartRef.value)

  const data = (reportData.value.businessTypeAreas || []).map((item, i) => ({
    name: item.businessType || '未分类',
    value: item.area || 0
  }))

  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  const colors = ['#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE', '#AB9DF2', '#F7BA41', '#4DC895']

  bizPieChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} m² ({d}%)',
      backgroundColor: bgColor,
      borderColor: bgColor
    },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center',
      textStyle: { color: textColor, fontSize: 11 },
      itemWidth: 12,
      itemHeight: 12
    },
    color: colors,
    series: [{
      name: t('report.brandStructure.bizAreaDistribution'),
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['35%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 4, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 1 },
      label: { show: false },
      emphasis: {
        label: { show: true, fontWeight: 'bold', fontSize: 13 }
      },
      data
    }]
  })
}

function initGradeChart() {
  if (!gradeChartRef.value) return
  if (gradeChartRef.value.clientWidth === 0) { setTimeout(() => initGradeChart(), 100); return }
  if (gradeChart) gradeChart.dispose()
  gradeChart = echarts.init(gradeChartRef.value)

  const data = (reportData.value.brandGrades || []).map(item => ({
    name: item.grade || '未知',
    value: item.area || 0
  }))

  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const splitLineColor = isDark ? '#1E3048' : '#F2F6FC'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  gradeChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: bgColor, borderColor: bgColor },
    grid: { left: '3%', right: '4%', bottom: '10%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: data.map(d => d.name),
      axisLabel: { color: textColor, fontSize: 11 },
      axisLine: { lineStyle: { color: splitLineColor } }
    },
    yAxis: {
      type: 'value',
      name: 'm²',
      axisLabel: { color: textColor },
      axisLine: { lineStyle: { color: splitLineColor } },
      splitLine: { lineStyle: { color: splitLineColor } }
    },
    color: ['#91CC75', '#FAC858', '#5470C6'],
    series: [{
      name: t('report.brandStructure.brandGradeDistribution'),
      type: 'bar',
      data,
      barWidth: '50%',
      itemStyle: { borderRadius: [4, 4, 0, 0] },
      label: { show: true, position: 'top', formatter: '{c}', fontSize: 10 }
    }]
  })
}

function initTypeChart() {
  if (!typeChartRef.value) return
  if (typeChartRef.value.clientWidth === 0) { setTimeout(() => initTypeChart(), 100); return }
  if (typeChart) typeChart.dispose()
  typeChart = echarts.init(typeChartRef.value)

  const data = (reportData.value.brandTypes || []).map(item => ({
    name: item.typeName || '标准铺',
    value: item.area || 0
  }))

  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  const colors = ['#EE6666', '#FAC858', '#91CC75']

  typeChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} m² ({d}%)',
      backgroundColor: bgColor,
      borderColor: bgColor
    },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center',
      textStyle: { color: textColor, fontSize: 11 }
    },
    color: colors,
    series: [{
      name: t('report.brandStructure.brandTypeDistribution'),
      type: 'pie',
      radius: ['35%', '65%'],
      center: ['35%', '50%'],
      roseType: 'area',
      itemStyle: { borderRadius: 4, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 1 },
      label: { show: false },
      data
    }]
  })
}

function handleResize() {
  bizPieChart?.resize()
  gradeChart?.resize()
  typeChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  bizPieChart?.dispose()
  gradeChart?.dispose()
  typeChart?.dispose()
})
</script>

<style lang="scss" scoped>
.brand-structure-page {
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
  .kpi-value { font-size: 26px; font-weight: 600; color: var(--text-primary); }
  .kpi-value.primary { color: var(--primary); }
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
</style>
