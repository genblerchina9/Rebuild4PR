<template>
  <div class="sales-efficiency-page">
    <!-- 筛选栏 -->
    <ReportFilter
      ref="filterRef"
      date-type="monthrange"
      date-label="统计月份"
      :show-export="true"
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI 卡片行 -->
    <el-row :gutter="12" class="kpi-cards">
      <el-col :span="5">
        <div class="kpi-card sales">
          <div class="kpi-icon">
            <Icon name="Banknote" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">总销售额</div>
            <div class="kpi-value">{{ formatMoney(reportData.totalSales) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="5">
        <div class="kpi-card area">
          <div class="kpi-icon">
            <Icon name="Maximize" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">已租面积 (m²)</div>
            <div class="kpi-value">{{ formatNum(reportData.totalRentedArea) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="5">
        <div class="kpi-card efficiency">
          <div class="kpi-icon">
            <Icon name="TrendingUp" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">整体坪效 (元/m²)</div>
            <div class="kpi-value">{{ formatNum(reportData.overallEfficiency) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="5">
        <div class="kpi-card" :class="growthClass">
          <div class="kpi-icon">
            <Icon :name="reportData.momGrowth >= 0 ? 'TrendingUp' : 'TrendingDown'" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">环比增长</div>
            <div class="kpi-value">{{ reportData.momGrowth != null ? (reportData.momGrowth >= 0 ? '+' : '') + Number(reportData.momGrowth).toFixed(1) + '%' : '--' }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card" :class="{ 'kpi-up': reportData.yoyGrowth >= 0, 'kpi-down': reportData.yoyGrowth < 0 }">
          <div class="kpi-icon">
            <Icon :name="reportData.yoyGrowth >= 0 ? 'ArrowUpRight' : 'ArrowDownRight'" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">同比变化</div>
            <div class="kpi-value">{{ reportData.yoyGrowth != null ? (reportData.yoyGrowth >= 0 ? '+' : '') + Number(reportData.yoyGrowth).toFixed(1) + '%' : '--' }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :span="14">
        <div class="chart-card">
          <div class="chart-title">月度销售趋势</div>
          <div ref="trendChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :span="10">
        <div class="chart-card">
          <div class="chart-title">业态销售额占比</div>
          <div ref="pieChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 坪效排名 -->
    <el-row :gutter="16" class="rank-row">
      <el-col :span="12">
        <div class="chart-card">
          <div class="chart-title rank-title">
            <span class="rank-badge top">TOP</span>
            坪效排名前10
          </div>
          <el-table :data="reportData.topShops" size="small" stripe max-height="380">
            <el-table-column type="index" label="#" width="40" />
            <el-table-column prop="shopName" label="资产" min-width="100" show-overflow-tooltip />
            <el-table-column prop="merchantName" label="商户" min-width="100" show-overflow-tooltip />
            <el-table-column prop="floorName" label="楼层" width="100" show-overflow-tooltip />
            <el-table-column prop="salesAmount" label="销售额" width="100" align="right">
              <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
            </el-table-column>
            <el-table-column prop="efficiency" label="坪效" width="90" align="right">
              <template #default="{ row }">{{ formatNum(row.efficiency) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="chart-card">
          <div class="chart-title rank-title">
            <span class="rank-badge bottom">LOW</span>
            坪效排名末10
          </div>
          <el-table :data="reportData.bottomShops" size="small" stripe max-height="380">
            <el-table-column type="index" label="#" width="40" />
            <el-table-column prop="shopName" label="资产" min-width="100" show-overflow-tooltip />
            <el-table-column prop="merchantName" label="商户" min-width="100" show-overflow-tooltip />
            <el-table-column prop="floorName" label="楼层" width="100" show-overflow-tooltip />
            <el-table-column prop="salesAmount" label="销售额" width="100" align="right">
              <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
            </el-table-column>
            <el-table-column prop="efficiency" label="坪效" width="90" align="right">
              <template #default="{ row }">{{ formatNum(row.efficiency) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { getSalesEfficiency } from '@/api/report/index'
import { exportMultiSheetExcel } from '@/utils/excelExport'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const filterRef = ref(null)
const reportData = ref({
  totalSales: 0,
  totalRentedArea: 0,
  overallEfficiency: 0,
  momGrowth: null,
  salesByBusinessType: [],
  topShops: [],
  bottomShops: [],
  monthlyTrend: []
})

const growthClass = computed(() => {
  const g = reportData.value.momGrowth
  if (g == null) return 'neutral'
  return g >= 0 ? 'growth' : 'decline'
})

const trendChartRef = ref(null)
const pieChartRef = ref(null)
let trendChart = null
let pieChart = null

const formatMoney = (val) => {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const formatNum = (val) => {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function initTrendChart(trends) {
  if (!trendChartRef.value) return
  if (trendChartRef.value.clientWidth === 0) { setTimeout(() => initTrendChart(trends), 100); return }
  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const axisTextColor = isDark ? '#94A3B8' : '#909399'
  const splitLineColor = isDark ? '#1E3048' : '#F2F6FC'

  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['销售额', '平均坪效'], bottom: 0, textStyle: { fontSize: 12 } },
    grid: { left: '3%', right: '4%', bottom: '14%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: trends.map(t => t.yearMonth),
      axisLabel: { fontSize: 11, color: axisTextColor }
    },
    yAxis: [
      {
        type: 'value', name: '销售额',
        axisLabel: {
          fontSize: 11, color: axisTextColor,
          formatter: v => v >= 10000 ? (v / 10000).toFixed(0) + '万' : v
        },
        splitLine: { lineStyle: { color: splitLineColor, type: 'dashed' } }
      },
      {
        type: 'value', name: '坪效(元/m²)',
        axisLabel: { fontSize: 11, color: axisTextColor },
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: '销售额', type: 'bar', barWidth: 24,
        itemStyle: { color: '#409EFF', borderRadius: [4, 4, 0, 0] },
        data: trends.map(t => Number(t.totalSales || 0))
      },
      {
        name: '平均坪效', type: 'line', yAxisIndex: 1, smooth: true,
        symbol: 'circle', symbolSize: 6,
        lineStyle: { width: 2, color: '#E6A23C' },
        itemStyle: { color: '#E6A23C' },
        data: trends.map(t => Number(t.avgEfficiency || 0))
      }
    ]
  })
}

function initPieChart(bizData) {
  if (!pieChartRef.value) return
  if (pieChartRef.value.clientWidth === 0) { setTimeout(() => initPieChart(bizData), 100); return }
  if (pieChart) pieChart.dispose()
  pieChart = echarts.init(pieChartRef.value)

  const isDark = document.documentElement.classList.contains('dark')
  const colors = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#9B59B6', '#1ABC9C']

  pieChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { orient: 'horizontal', bottom: 0, textStyle: { fontSize: 12, color: isDark ? '#94A3B8' : '#606266' } },
    series: [{
      type: 'pie', radius: ['35%', '65%'], center: ['50%', '45%'],
      avoidLabelOverlap: true,
      label: { show: true, formatter: '{b}\n{d}%', fontSize: 11, color: isDark ? '#CBD5E1' : '#303133' },
      labelLine: { lineStyle: { color: isDark ? '#1E3048' : '#DCDFE6' } },
      data: (bizData || []).map((item, i) => ({
        name: item.businessType,
        value: Number(item.salesAmount || 0),
        itemStyle: { color: colors[i % colors.length] }
      }))
    }]
  })
}

const loadData = async (params = {}) => {
  try {
    const res = await getSalesEfficiency(params)
    const data = res.data || res
    if (!data) return

    reportData.value = {
      totalSales: data.totalSales ?? 0,
      totalRentedArea: data.totalRentedArea ?? 0,
      overallEfficiency: data.overallEfficiency ?? 0,
      momGrowth: data.momGrowth ?? null,
      salesByBusinessType: data.salesByBusinessType || [],
      topShops: data.topShops || [],
      bottomShops: data.bottomShops || [],
      monthlyTrend: data.monthlyTrend || []
    }

    nextTick(() => {
      initTrendChart(reportData.value.monthlyTrend)
      initPieChart(reportData.value.salesByBusinessType)
    })
  } catch (error) {
    console.error('Load sales efficiency failed:', error)
  }
}

const handleSearch = (params) => { loadData(params) }

const handleExport = () => {
  const rankColumns = [
    { key: 'shopName', title: '资产' },
    { key: 'merchantName', title: '商户' },
    { key: 'floorName', title: '楼层' },
    { key: 'salesAmount', title: '销售额' },
    { key: 'efficiency', title: '坪效' }
  ]
  const trendColumns = [
    { key: 'yearMonth', title: '月份' },
    { key: 'totalSales', title: '销售额' },
    { key: 'avgEfficiency', title: '平均坪效' }
  ]
  const bizColumns = [
    { key: 'businessType', title: '业态' },
    { key: 'salesAmount', title: '销售额' },
    { key: 'salesRatio', title: '占比(%)' }
  ]

  exportMultiSheetExcel([
    { data: reportData.value.monthlyTrend, columns: trendColumns, sheetName: '月度趋势' },
    { data: reportData.value.salesByBusinessType, columns: bizColumns, sheetName: '业态销售' },
    { data: reportData.value.topShops, columns: rankColumns, sheetName: '坪效TOP10' },
    { data: reportData.value.bottomShops, columns: rankColumns, sheetName: '坪效末10' }
  ], '销售坪效分析报表')

  ElMessage.success('导出成功')
}

function handleResize() {
  trendChart?.resize()
  pieChart?.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
})
</script>

<style lang="scss" scoped>
.sales-efficiency-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .kpi-cards {
    margin-bottom: 16px;

    .kpi-card {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 20px;
      min-height: 88px;
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;

      .kpi-icon {
        width: 48px;
        height: 48px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;
        background: var(--bg-info-light);
        color: var(--primary);
      }

      .kpi-content {
        flex: 1;
        min-width: 0;
        .kpi-label { font-size: 13px; color: var(--text-secondary); margin-bottom: 6px; }
        .kpi-value { font-size: 20px; font-weight: 700; color: var(--text-primary); }
      }

      &.sales .kpi-icon { background: rgba(64,158,255,0.1); color: var(--primary); }
      &.sales .kpi-value { color: var(--primary); }
      &.kpi-up { border-left: 3px solid var(--success); }
      &.kpi-down { border-left: 3px solid var(--danger); }
      &.area .kpi-icon { background: rgba(103,194,58,0.1); color: var(--success); }
      &.efficiency .kpi-icon { background: rgba(230,162,60,0.1); color: var(--warning); }
      &.growth .kpi-icon { background: rgba(103,194,58,0.1); color: var(--success); }
      &.growth .kpi-value { color: var(--success); }
      &.decline .kpi-icon { background: rgba(245,108,108,0.1); color: var(--danger); }
      &.decline .kpi-value { color: var(--danger); }
    }
  }

  .chart-row { margin-bottom: 16px; }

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

    .chart-canvas { height: 350px; }
  }

  .rank-row { margin-bottom: 16px; }

  .rank-title {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .rank-badge {
    display: inline-block;
    padding: 2px 8px;
    border-radius: 4px;
    font-size: 11px;
    font-weight: 700;
    color: #fff;

    &.top { background: var(--success); }
    &.bottom { background: var(--danger); }
  }
}
</style>
