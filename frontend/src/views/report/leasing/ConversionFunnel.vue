<template>
  <div class="conversion-funnel-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      @search="handleSearch"
    />

    <!-- KPI 指标卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="8">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.conversionFunnel.overallConversionRate') }}</div>
          <div class="kpi-value primary">{{ formatPercent(reportData.overallConversionRate) }}</div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.conversionFunnel.intentionLossRate') }}</div>
          <div class="kpi-value danger">{{ formatPercent(reportData.intentionLossRate) }}</div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="kpi-card">
          <div class="kpi-label">{{ t('report.conversionFunnel.activeContractCount') }}</div>
          <div class="kpi-value">{{ reportData.activeContractCount ?? '-' }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <!-- 漏斗图 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.conversionFunnel.funnelChart') }}</div>
          <div ref="funnelChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <!-- 转化率柱状图 -->
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.conversionFunnel.conversionChart') }}</div>
          <div ref="barChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 漏斗阶段表格 -->
    <div class="funnel-table-card">
      <div class="section-title">{{ t('report.conversionFunnel.title') }}</div>
      <el-table :data="reportData.stages" size="small" stripe>
        <el-table-column prop="stageName" :label="t('report.conversionFunnel.stageNegotiation')" min-width="140" />
        <el-table-column prop="count" label="数量" align="center" min-width="100">
          <template #default="{ row }">{{ row.count ?? 0 }}</template>
        </el-table-column>
        <el-table-column prop="ratio" :label="t('report.conversionFunnel.conversionRate')" align="center" min-width="100">
          <template #default="{ row }">{{ formatPercent(row.ratio) }}</template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 说明 -->
    <div class="description-section">
      <div class="desc-title">
        <Icon name="Info" :size="16" />
        <span>{{ t('report.collection.descTitle') }}</span>
      </div>
      <ul class="desc-list">
        <li>{{ t('report.conversionFunnel.desc1') }}</li>
        <li>{{ t('report.conversionFunnel.desc2') }}</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getConversionFunnel } from '@/api/report/index'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()
const loading = ref(false)
const reportData = ref({
  negotiationCount: 0,
  intentionTotal: 0,
  activeIntentionCount: 0,
  convertedCount: 0,
  activeContractCount: 0,
  overallConversionRate: null,
  intentionLossRate: null,
  stages: [],
  conversionRates: []
})

const funnelChartRef = ref(null)
const barChartRef = ref(null)
const filterRef = ref(null)
let funnelChart = null
let barChart = null

function formatPercent(val) {
  if (val == null) return '--'
  return Number(val).toFixed(1) + '%'
}

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getConversionFunnel(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initFunnelChart()
      initBarChart()
    }
  } catch (e) {
    console.error('获取意向转化漏斗数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function initFunnelChart() {
  if (!funnelChartRef.value) return
  if (funnelChartRef.value.clientWidth === 0) { setTimeout(() => initFunnelChart(), 100); return }
  if (funnelChart) funnelChart.dispose()
  funnelChart = echarts.init(funnelChartRef.value)

  const stages = reportData.value.stages || []
  const funnelData = stages.map((s, i) => ({
    name: s.stageName,
    value: s.count || 0
  }))

  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  funnelChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}',
      backgroundColor: bgColor,
      borderColor: bgColor
    },
    color: ['#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE'],
    series: [{
      name: t('report.conversionFunnel.funnelChart'),
      type: 'funnel',
      left: '10%',
      top: 20,
      bottom: 20,
      width: '80%',
      min: 0,
      max: 100,
      minSize: '0%',
      maxSize: '100%',
      sort: 'none',
      gap: 2,
      label: {
        show: true,
        position: 'inside',
        color: '#fff',
        formatter: '{b}\n{c}',
        fontSize: 12
      },
      labelLine: { show: false },
      itemStyle: { borderColor: isDark ? '#1E293B' : '#FFFFFF', borderWidth: 1 },
      data: funnelData
    }]
  })
}

function initBarChart() {
  if (!barChartRef.value) return
  if (barChartRef.value.clientWidth === 0) { setTimeout(() => initBarChart(), 100); return }
  if (barChart) barChart.dispose()
  barChart = echarts.init(barChartRef.value)

  const rates = reportData.value.conversionRates || []
  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const splitLineColor = isDark ? '#1E3048' : '#F2F6FC'

  barChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: isDark ? '#1E293B' : '#FFFFFF', borderColor: isDark ? '#1E293B' : '#FFFFFF' },
    grid: { left: '3%', right: '4%', bottom: '10%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: rates.map(r => `${r.fromStage} → ${r.toStage}`),
      axisLabel: { color: textColor, rotate: 15, fontSize: 11 },
      axisLine: { lineStyle: { color: splitLineColor } }
    },
    yAxis: {
      type: 'value',
      name: '%',
      axisLabel: { color: textColor, formatter: '{value}%' },
      axisLine: { lineStyle: { color: splitLineColor } },
      splitLine: { lineStyle: { color: splitLineColor } }
    },
    series: [{
      name: t('report.conversionFunnel.conversionRate'),
      type: 'bar',
      data: rates.map(r => ({
        value: r.rate || 0,
        itemStyle: {
          color: (r.rate || 0) >= 50 ? '#73C0DE' : (r.rate || 0) >= 20 ? '#FAC858' : '#EE6666'
        }
      })),
      label: { show: true, position: 'top', formatter: '{c}%', fontSize: 11, color: textColor }
    }]
  })
}

function handleResize() {
  funnelChart?.resize()
  barChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  funnelChart?.dispose()
  barChart?.dispose()
})
</script>

<style lang="scss" scoped>
.conversion-funnel-page {
  padding: 16px;
}

.kpi-row {
  margin-bottom: 16px;
}

.kpi-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  text-align: center;
  box-shadow: var(--shadow-sm);

  .kpi-label {
    font-size: 13px;
    color: var(--text-secondary);
    margin-bottom: 8px;
  }

  .kpi-value {
    font-size: 28px;
    font-weight: 600;
    color: var(--text-primary);

    &.primary { color: var(--primary); }
    &.success { color: var(--success); }
    &.danger { color: var(--danger); }
  }
}

.chart-row {
  margin-bottom: 16px;
}

.chart-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);
  height: 360px;

  .chart-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 12px;
  }

  .chart-canvas {
    height: calc(100% - 30px);
    min-height: 280px;
  }
}

.funnel-table-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);
  margin-bottom: 16px;

  .section-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 12px;
  }
}

.description-section {
  background: var(--bg-info-light);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 12px 16px;

  .desc-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 8px;
  }

  .desc-list {
    margin: 0;
    padding-left: 20px;
    font-size: 12px;
    color: var(--text-secondary);

    li { margin-bottom: 4px; }
  }
}
</style>
