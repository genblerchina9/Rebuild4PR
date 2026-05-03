<template>
  <div class="sales-statistics-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      date-type="monthrange"
      date-label="统计月份"
      :show-export="true"
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI 卡片 -->
    <el-row :gutter="12" class="kpi-row">
      <el-col :span="4">
        <div class="kpi-card sales">
          <div class="kpi-icon"><Icon name="Banknote" :size="20" /></div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.salesStatistics.monthlySales') }}</div>
            <div class="kpi-value">{{ formatMoney(reportData.monthlySales) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card area">
          <div class="kpi-icon"><Icon name="TrendingUp" :size="20" /></div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.salesStatistics.yearlySales') }}</div>
            <div class="kpi-value">{{ formatMoney(reportData.yearlySales) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card" :class="growthClass">
          <div class="kpi-icon">
            <Icon :name="reportData.momGrowth >= 0 ? 'TrendingUp' : 'TrendingDown'" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.salesStatistics.momGrowth') }}</div>
            <div class="kpi-value">{{ formatGrowth(reportData.momGrowth) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card" :class="{ 'kpi-up': reportData.yoyGrowth >= 0, 'kpi-down': reportData.yoyGrowth < 0 }">
          <div class="kpi-icon">
            <Icon :name="reportData.yoyGrowth >= 0 ? 'ArrowUpRight' : 'ArrowDownRight'" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.salesStatistics.yoyGrowth') }}</div>
            <div class="kpi-value">{{ formatGrowth(reportData.yoyGrowth) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card">
          <div class="kpi-icon"><Icon name="ShoppingBag" :size="20" /></div>
          <div class="kpi-content">
            <div class="kpi-label">{{ t('report.salesStatistics.reportedShopCount') }}</div>
            <div class="kpi-value">{{ reportData.reportedShopCount ?? '-' }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="14">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.salesStatistics.monthlyTrend') }}</div>
          <div ref="trendChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="10">
        <div class="chart-card">
          <div class="chart-title">{{ t('report.salesStatistics.bizSalesDistribution') }}</div>
          <div ref="pieChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 排名表格 -->
    <el-row :gutter="16" class="rank-row">
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title rank-title">
            <span class="rank-badge top">TOP</span>
            {{ t('report.salesStatistics.topShopsTitle') }}
          </div>
          <el-table :data="reportData.topShops" size="small" stripe max-height="360">
            <el-table-column type="index" label="#" width="40" />
            <el-table-column prop="shopName" :label="t('report.salesStatistics.colShopName')" min-width="100" show-overflow-tooltip />
            <el-table-column prop="merchantName" :label="t('report.salesStatistics.colMerchant')" min-width="100" show-overflow-tooltip />
            <el-table-column prop="floorName" :label="t('report.salesStatistics.colFloor')" width="100" show-overflow-tooltip />
            <el-table-column prop="salesAmount" :label="t('report.salesStatistics.colSalesAmount')" width="120" align="right">
              <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="chart-card">
          <div class="chart-title rank-title">
            <span class="rank-badge top">TOP</span>
            {{ t('report.salesStatistics.topBrandsTitle') }}
          </div>
          <el-table :data="reportData.topBrands" size="small" stripe max-height="360">
            <el-table-column type="index" label="#" width="40" />
            <el-table-column prop="brandName" :label="t('report.salesStatistics.colBrand')" min-width="120" show-overflow-tooltip />
            <el-table-column prop="businessType" :label="t('report.salesStatistics.colFloor')" width="100" show-overflow-tooltip />
            <el-table-column prop="shopCount" :label="t('report.salesStatistics.colShopName')" width="80" align="center">
              <template #default="{ row }">{{ row.shopCount ?? '-' }}</template>
            </el-table-column>
            <el-table-column prop="salesAmount" :label="t('report.salesStatistics.colSalesAmount')" width="120" align="right">
              <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getSalesStatistics } from '@/api/report/index'
import { exportMultiSheetExcel } from '@/utils/excelExport'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()
const loading = ref(false)
const filterRef = ref(null)

const reportData = ref({
  monthlySales: 0,
  yearlySales: 0,
  momGrowth: null,
  yoyGrowth: null,
  reportedShopCount: 0,
  monthlyTrends: [],
  salesByBusinessType: [],
  topShops: [],
  topBrands: []
})

const trendChartRef = ref(null)
const pieChartRef = ref(null)
let trendChart = null
let pieChart = null

const growthClass = computed(() => {
  const g = reportData.value.momGrowth
  if (g == null) return ''
  return g >= 0 ? 'growth' : 'decline'
})

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatGrowth(val) {
  if (val == null) return '--'
  return (val >= 0 ? '+' : '') + Number(val).toFixed(1) + '%'
}

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getSalesStatistics(params)
    if (res.code === 200 || res.code === 0) {
      reportData.value = res.data || res.result || {}
      await nextTick()
      initTrendChart()
      initPieChart()
    }
  } catch (e) {
    console.error('获取销售额统计数据失败', e)
  } finally {
    loading.value = false
  }
}

function handleSearch(params) {
  fetchData(params)
}

function handleExport() {
  exportMultiSheetExcel([{
    title: '销售额统计',
    data: reportData.value.topShops || [],
    columns: [
      { key: 'shopName', title: '资产' },
      { key: 'merchantName', title: '商户' },
      { key: 'floorName', title: '楼层' },
      { key: 'salesAmount', title: '销售额' }
    ]
  }])
}

function initTrendChart() {
  if (!trendChartRef.value) return
  if (trendChartRef.value.clientWidth === 0) { setTimeout(() => initTrendChart(), 100); return }
  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)

  const trends = reportData.value.monthlyTrends || []
  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const splitLineColor = isDark ? '#1E3048' : '#F2F6FC'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  trendChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: bgColor, borderColor: bgColor },
    legend: { data: [t('report.salesStatistics.monthlySales')], bottom: 0, textStyle: { fontSize: 12, color: textColor } },
    grid: { left: '3%', right: '4%', bottom: '14%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: trends.map(t => t.yearMonth),
      axisLabel: { color: textColor, fontSize: 11 },
      axisLine: { lineStyle: { color: splitLineColor } }
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: textColor, formatter: val => (val / 10000).toFixed(0) + 'w' },
      axisLine: { lineStyle: { color: splitLineColor } },
      splitLine: { lineStyle: { color: splitLineColor } }
    },
    series: [{
      name: t('report.salesStatistics.monthlySales'),
      type: 'line',
      smooth: true,
      data: trends.map(t => t.salesAmount),
      areaStyle: { color: 'rgba(59, 130, 246, 0.1)' },
      lineStyle: { color: '#3B82F6', width: 2 },
      itemStyle: { color: '#3B82F6' },
      label: { show: false }
    }]
  })
}

function initPieChart() {
  if (!pieChartRef.value) return
  if (pieChartRef.value.clientWidth === 0) { setTimeout(() => initPieChart(), 100); return }
  if (pieChart) pieChart.dispose()
  pieChart = echarts.init(pieChartRef.value)

  const data = (reportData.value.salesByBusinessType || []).map(item => ({
    name: item.businessType || '未分类',
    value: item.salesAmount || 0
  }))

  const isDark = document.documentElement.classList.contains('dark')
  const textColor = isDark ? '#E2E8F0' : '#374151'
  const bgColor = isDark ? '#1E293B' : '#FFFFFF'

  const colors = ['#5470C6', '#91CC75', '#FAC858', '#EE6666', '#73C0DE', '#AB9DF2']

  pieChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)', backgroundColor: bgColor, borderColor: bgColor },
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
      name: t('report.salesStatistics.bizSalesDistribution'),
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['35%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 4, borderColor: isDark ? '#1E293B' : '#fff', borderWidth: 1 },
      label: { show: false },
      emphasis: { label: { show: true, fontWeight: 'bold', fontSize: 13 } },
      data
    }]
  })
}

function handleResize() {
  trendChart?.resize()
  pieChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
})
</script>

<style lang="scss" scoped>
.sales-statistics-page { padding: 16px; }

.kpi-row { margin-bottom: 16px; }

.kpi-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  box-shadow: var(--shadow-sm);

  .kpi-icon {
    width: 44px;
    height: 44px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    background: var(--primary-alpha);
    color: var(--primary);
  }

  &.sales .kpi-icon { background: var(--warning-alpha); color: var(--warning); }
  &.area .kpi-icon { background: var(--success-alpha); color: var(--success); }
  &.growth .kpi-icon { background: var(--success-alpha); color: var(--success); }
  &.decline .kpi-icon { background: var(--danger-alpha); color: var(--danger); }
  &.kpi-up { border-left: 3px solid var(--success); }
  &.kpi-down { border-left: 3px solid var(--danger); }

  .kpi-content {
    flex: 1;
    min-width: 0;
  }

  .kpi-label { font-size: 12px; color: var(--text-secondary); margin-bottom: 4px; }
  .kpi-value { font-size: 18px; font-weight: 700; color: var(--text-primary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
}

.chart-row { margin-bottom: 16px; }

.chart-card {
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  padding: 16px;
  box-shadow: var(--shadow-sm);
  height: 340px;

  .chart-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 12px;

    &.rank-title { display: flex; align-items: center; gap: 8px; }
  }

  .chart-canvas { height: calc(100% - 30px); min-height: 260px; }

  .rank-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 20px;
    border-radius: 4px;
    font-size: 10px;
    font-weight: 700;
    color: #fff;

    &.top { background: var(--primary); }
    &.bottom { background: var(--text-placeholder); }
  }
}

.rank-row { margin-bottom: 16px; }
</style>
