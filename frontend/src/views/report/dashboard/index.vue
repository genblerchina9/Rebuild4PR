<template>
  <div class="dashboard-page" v-loading="loading">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      date-type="month"
      date-label="统计月份"
      month-placeholder="选择月份"
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- 第一行：核心KPI卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="4">
        <div class="kpi-card lease">
          <div class="kpi-label">出租率</div>
          <div class="kpi-value">{{ formatPercent(kpi.leaseRate) }}</div>
          <div class="kpi-sub">{{ formatArea(kpi.rentedArea) }} / {{ formatArea(kpi.totalArea) }} m²</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card sign">
          <div class="kpi-label">签约率</div>
          <div class="kpi-value">{{ formatPercent(kpi.signRate) }}</div>
          <div class="kpi-sub">总铺位 {{ kpi.totalShops || '-' }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card open">
          <div class="kpi-label">开业率</div>
          <div class="kpi-value">{{ formatPercent(kpi.openRate) }}</div>
          <div class="kpi-sub"> </div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card collection">
          <div class="kpi-label">收缴率</div>
          <div class="kpi-value" :class="kpi.collectionRate >= 90 ? 'good' : 'bad'">{{ formatPercent(kpi.collectionRate) }}</div>
          <div class="kpi-sub">{{ kpi.overdueCount > 0 ? "逾期 " + kpi.overdueCount + " 笔" : " " }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card sales">
          <div class="kpi-label">总销售额</div>
          <div class="kpi-value">{{ formatWan(kpi.totalSales) }}</div>
          <div class="kpi-sub">{{ kpi.momGrowth != null ? (kpi.momGrowth >= 0 ? "环比 +" : "环比 ") + Number(kpi.momGrowth).toFixed(1) + "%" : " " }}</div>
        </div>
      </el-col>
      <el-col :span="4">
        <div class="kpi-card efficiency">
          <div class="kpi-label">整体坪效</div>
          <div class="kpi-value">{{ formatNum(kpi.overallEfficiency) }}</div>
          <div class="kpi-sub">元/m²/月</div>
        </div>
      </el-col>
    </el-row>

    <!-- 第二行：进度分布 + 月度趋势 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :span="8">
        <div class="chart-card">
          <div class="chart-title">招商进度分布</div>
          <div ref="progressPieRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="chart-card">
          <div class="chart-title">月度销售趋势</div>
          <div ref="trendChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="chart-card">
          <div class="chart-title">逾期金额分布</div>
          <div ref="overdueChartRef" class="chart-canvas"></div>
        </div>
      </el-col>
    </el-row>

    <!-- 第三行：预警信息 -->
    <el-row :gutter="16" class="alert-row">
      <el-col :span="12">
        <div class="alert-card">
          <div class="alert-title">
            <Icon name="AlertCircle" :size="18" />
            <span>逾期账单预警</span>
            <el-tag v-if="kpi.overdueAmount > 0" type="danger" size="small">
              {{ formatWan(kpi.overdueAmount) }}
            </el-tag>
          </div>
          <div class="alert-content" v-if="overdueBuckets.length > 0">
            <div v-for="bucket in overdueBuckets" :key="bucket.range" class="bucket-item">
              <span class="bucket-range">{{ bucket.range }}</span>
              <span class="bucket-count">{{ bucket.count }} 笔</span>
              <span class="bucket-amount">{{ formatMoney(bucket.amount) }} 元</span>
            </div>
          </div>
          <el-empty v-else description="暂无逾期" :image-size="60" />
        </div>
      </el-col>
      <el-col :span="12">
        <div class="alert-card">
          <div class="alert-title">
            <Icon name="Clock" :size="18" />
            <span>合同到期预警</span>
          </div>
          <div class="alert-content" v-if="expiryBuckets.length > 0">
            <div v-for="bucket in expiryBuckets" :key="bucket.label" class="bucket-item">
              <span class="bucket-range">{{ bucket.label }}</span>
              <span class="bucket-count">{{ bucket.count }} 份</span>
            </div>
          </div>
          <el-empty v-else description="暂无到期预警" :image-size="60" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getDashboardKPI } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'

const loading = ref(false)
const kpi = ref({
  leaseRate: 0, totalArea: 0, rentedArea: 0,
  signRate: 0, openRate: 0, totalShops: 0,
  collectionRate: 0, totalReceivable: 0, totalReceived: 0, overdueAmount: 0, overdueCount: 0,
  totalSales: 0, overallEfficiency: 0, momGrowth: null
})
const overdueBuckets = ref([])
const expiryBuckets = ref([])
const monthlyTrend = ref([])
const progressDistribution = ref([])

const progressPieRef = ref(null)
const trendChartRef = ref(null)
const overdueChartRef = ref(null)
const filterRef = ref(null)
let progressPie = null
let trendChart = null
let overdueChart = null

const STATUS_COLORS = {
  ENTERED: '#67C23A', RENOVATING: '#E6A23C', SIGNED: '#409EFF',
  ACTIVE: '#F56C6C', NEGOTIATING: '#909399', VACANT: '#C0C4CC',
  RESERVED: '#8E44AD', MAINTENANCE: '#E74C3C'
}
const STATUS_LABELS = {
  ENTERED: '已开业', RENOVATING: '装修中', SIGNED: '已签约',
  ACTIVE: '有意向', NEGOTIATING: '洽谈中', VACANT: '空置',
  RESERVED: '预留', MAINTENANCE: '维护中'
}

const formatPercent = v => v != null ? Number(v).toFixed(1) + '%' : '--'
const formatArea = v => v != null ? Number(v).toLocaleString('zh-CN', { maximumFractionDigits: 0 }) : '--'
const formatNum = v => v != null ? Number(v).toFixed(2) : '--'
const formatMoney = v => v != null ? Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : '--'
const formatWan = v => {
  if (v == null) return '--'
  const n = Number(v)
  if (n >= 10000) return (n / 10000).toFixed(1) + '万'
  return n.toLocaleString('zh-CN', { maximumFractionDigits: 0 })
}

function initProgressPie(data) {
  if (!progressPieRef.value || progressPieRef.value.clientWidth === 0) return
  if (progressPie) progressPie.dispose()
  progressPie = echarts.init(progressPieRef.value)
  const isDark = document.documentElement.classList.contains('dark')
  progressPie.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, textStyle: { fontSize: 11, color: isDark ? '#94A3B8' : '#606266' } },
    series: [{
      type: 'pie', radius: ['35%', '65%'], center: ['50%', '45%'],
      label: { show: true, formatter: '{b}\n{d}%', fontSize: 11, color: isDark ? '#CBD5E1' : '#303133' },
      labelLine: { lineStyle: { color: isDark ? '#1E3048' : '#DCDFE6' } },
      data: (data || []).map(item => ({
        name: STATUS_LABELS[item.status] || item.status,
        value: item.count,
        itemStyle: { color: STATUS_COLORS[item.status] || '#909399' }
      }))
    }]
  })
}

function initTrendChart(data) {
  if (!trendChartRef.value || trendChartRef.value.clientWidth === 0) return
  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(trendChartRef.value)
  const isDark = document.documentElement.classList.contains('dark')
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '10%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: (data || []).map(t => t.yearMonth),
      axisLabel: { fontSize: 11, color: isDark ? '#94A3B8' : '#909399' }
    },
    yAxis: {
      type: 'value',
      axisLabel: { fontSize: 11, color: isDark ? '#94A3B8' : '#909399', formatter: v => v >= 10000 ? (v / 10000).toFixed(0) + '万' : v },
      splitLine: { lineStyle: { color: isDark ? '#1E3048' : '#F2F6FC', type: 'dashed' } }
    },
    series: [{
      type: 'bar', barWidth: 20,
      itemStyle: { color: '#409EFF', borderRadius: [4, 4, 0, 0] },
      data: (data || []).map(t => Number(t.totalSales || 0))
    }]
  })
}

function initOverdueChart(data) {
  if (!overdueChartRef.value || overdueChartRef.value.clientWidth === 0) return
  if (overdueChart) overdueChart.dispose()
  overdueChart = echarts.init(overdueChartRef.value)
  const isDark = document.documentElement.classList.contains('dark')
  overdueChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}元 ({d}%)' },
    legend: { bottom: 0, textStyle: { fontSize: 11, color: isDark ? '#94A3B8' : '#606266' } },
    series: [{
      type: 'pie', radius: ['35%', '65%'], center: ['50%', '45%'],
      label: { show: true, formatter: '{b}\n{c}元', fontSize: 11, color: isDark ? '#CBD5E1' : '#303133' },
      labelLine: { lineStyle: { color: isDark ? '#1E3048' : '#DCDFE6' } },
      data: (data || []).map(item => ({ name: item.range, value: Number(item.amount || 0) })),
      color: ['#E6A23C', '#F56C6C', '#E74C3C', '#909399']
    }]
  })
}

function handleExport() {
  const kpiRow = [{
    kpi: '出租率', value: formatPercent(kpi.value.leaseRate),
    detail: formatArea(kpi.value.rentedArea) + ' / ' + formatArea(kpi.value.totalArea) + ' m²'
  }, {
    kpi: '签约率', value: formatPercent(kpi.value.signRate),
    detail: '总铺位 ' + (kpi.value.totalShops || '-')
  }, {
    kpi: '开业率', value: formatPercent(kpi.value.openRate), detail: ''
  }, {
    kpi: '收缴率', value: formatPercent(kpi.value.collectionRate),
    detail: kpi.value.overdueCount > 0 ? '逾期 ' + kpi.value.overdueCount + ' 笔' : ''
  }, {
    kpi: '总销售额', value: formatWan(kpi.value.totalSales),
    detail: kpi.value.momGrowth != null ? '环比 ' + Number(kpi.value.momGrowth).toFixed(1) + '%' : ''
  }, {
    kpi: '整体坪效', value: formatNum(kpi.value.overallEfficiency),
    detail: '元/m²/月'
  }]
  const columns = [
    { key: 'kpi', title: '指标' },
    { key: 'value', title: '数值' },
    { key: 'detail', title: '说明' }
  ]
  exportToExcel(kpiRow, columns, '总经理驾驶舱_' + new Date().toISOString().slice(0, 10))
  ElMessage.success('导出成功')
}

const handleSearch = (params) => { loadData(params) }

async function loadData(params = {}) {
  loading.value = true
  try {
    const res = await getDashboardKPI(params)
    const data = res.data || res
    if (!data) return

    kpi.value = {
      leaseRate: data.leaseRate ?? 0, totalArea: data.totalArea ?? 0, rentedArea: data.rentedArea ?? 0,
      signRate: data.signRate ?? 0, openRate: data.openRate ?? 0, totalShops: data.totalShops ?? 0,
      collectionRate: data.collectionRate ?? 0, totalReceivable: data.totalReceivable ?? 0,
      totalReceived: data.totalReceived ?? 0, overdueAmount: data.overdueAmount ?? 0, overdueCount: data.overdueCount ?? 0,
      totalSales: data.totalSales ?? 0, overallEfficiency: data.overallEfficiency ?? 0, momGrowth: data.momGrowth ?? null
    }
    overdueBuckets.value = data.overdueBuckets || []
    monthlyTrend.value = data.monthlyTrend || []
    progressDistribution.value = data.progressDistribution || []

    // Parse expiry buckets
    const rawBuckets = data.contractExpiryBuckets || []
    expiryBuckets.value = rawBuckets.map(b => ({
      label: `${b.within30 ? '≤30天' : b.within90 ? '≤90天' : b.within180 ? '≤180天' : '≤365天'}`,
      count: b.within30 || b.within90 || b.within180 || b.within365 || 0
    }))
    // Better: rawBuckets is a single map with within30/within90/within180/within365 keys
    if (rawBuckets.length === 1 && rawBuckets[0]) {
      const b = rawBuckets[0]
      expiryBuckets.value = [
        { label: '30天内', count: b.within30 || 0 },
        { label: '90天内', count: b.within90 || 0 },
        { label: '180天内', count: b.within180 || 0 },
        { label: '365天内', count: b.within365 || 0 }
      ].filter(item => item.count > 0)
    }

    nextTick(() => {
      initProgressPie(progressDistribution.value)
      initTrendChart(monthlyTrend.value)
      initOverdueChart(overdueBuckets.value)
    })
  } catch (error) {
    console.error('Load dashboard KPI failed:', error)
  } finally {
    loading.value = false
  }
}

function handleResize() {
  progressPie?.resize()
  trendChart?.resize()
  overdueChart?.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  progressPie?.dispose()
  trendChart?.dispose()
  overdueChart?.dispose()
})
</script>

<style lang="scss" scoped>
.dashboard-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .kpi-row {
    margin-bottom: 16px;

    .kpi-card {
      padding: 16px 20px;
      min-height: 100px;
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;
      border-top: 3px solid var(--primary);

      .kpi-label {
        font-size: 12px;
        color: var(--text-secondary);
        margin-bottom: 8px;
        font-weight: 500;
      }

      .kpi-value {
        font-size: 24px;
        font-weight: 700;
        color: var(--text-primary);
        margin-bottom: 4px;
      }

      .kpi-sub {
        font-size: 11px;
        color: var(--text-secondary);
        min-height: 17px;
      }

      .good { color: var(--success); }
      .bad { color: var(--danger); }

      &.lease { border-top-color: var(--primary); }
      &.sign { border-top-color: var(--success); }
      &.open { border-top-color: var(--success); }
      &.collection { border-top-color: var(--warning); }
      &.sales { border-top-color: var(--warning); }
      &.efficiency { border-top-color: var(--primary); }
    }
  }

  .chart-row {
    margin-bottom: 16px;
  }

  .chart-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;

    .chart-title {
      font-size: 14px;
      font-weight: 600;
      color: var(--text-primary);
      margin-bottom: 12px;
      padding-left: 8px;
      border-left: 3px solid var(--primary);
    }

    .chart-canvas { height: 280px; }
  }

  .alert-row {
    .alert-card {
      background: var(--bg-card);
      border: 1px solid var(--border-base);
      border-radius: 8px;
      padding: 16px;

      .alert-title {
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: 14px;
        font-weight: 600;
        color: var(--text-primary);
        margin-bottom: 12px;
        padding-left: 8px;
        border-left: 3px solid var(--primary);
      }

      .alert-content {
        .bucket-item {
          display: flex;
          align-items: center;
          justify-content: space-between;
          padding: 10px 12px;
          border-radius: 6px;
          margin-bottom: 6px;
          background: var(--bg-section);

          .bucket-range {
            font-weight: 500;
            color: var(--text-primary);
          }

          .bucket-count {
            color: var(--text-secondary);
            font-size: 13px;
          }

          .bucket-amount {
            font-weight: 600;
            color: var(--danger);
            font-size: 13px;
          }
        }
      }
    }
  }
}
</style>
