<template>
  <div class="lease-rate-page">
    <!-- 筛选条件 -->
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      show-floor
      show-biz-type
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- 顶部总览卡片 -->
    <el-row :gutter="16" class="overview-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: var(--primary)">
              <Building2 :size="28" color="#fff" />
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ formatArea(overview.totalLeasableArea) }}</div>
              <div class="stat-label">{{ t('report.leaseRate.totalLeasableArea') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: var(--success)">
              <CheckCircle :size="28" color="#fff" />
            </div>
            <div class="stat-info">
              <div class="stat-value success">{{ formatArea(overview.leasedArea) }}</div>
              <div class="stat-label">{{ t('report.leaseRate.leasedArea') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: var(--warning)">
              <AlertCircle :size="28" color="#fff" />
            </div>
            <div class="stat-info">
              <div class="stat-value warning">{{ formatArea(overview.vacantArea) }}</div>
              <div class="stat-label">{{ t('report.leaseRate.vacantArea') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: var(--danger)">
              <PieChart :size="28" color="#fff" />
            </div>
            <div class="stat-info">
              <div class="stat-value primary">{{ formatPercent(overview.overallLeaseRate) }}</div>
              <div class="stat-label">{{ t('report.leaseRate.overallLeaseRate') }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- E4: 出租率环比趋势 -->
    <el-card v-if="leaseRateTrends.length" shadow="hover" class="chart-card" style="margin-bottom: 16px">
      <template #header>
        <div class="card-header"><span>近6月出租率趋势</span></div>
      </template>
      <div class="trend-row">
        <div v-for="item in leaseRateTrends" :key="item.yearMonth" class="trend-item">
          <div class="trend-month">{{ item.yearMonth }}</div>
          <div class="trend-rate" :class="getLeaseRateClass(Number(item.leaseRate || 0))">{{ Number(item.leaseRate || 0).toFixed(1) }}%</div>
          <div v-if="item.momChange != null" class="trend-change" :class="{ up: Number(item.momChange) > 0, down: Number(item.momChange) < 0 }">
            {{ Number(item.momChange) >= 0 ? '+' : '' }}{{ Number(item.momChange).toFixed(1) }}pp
          </div>
        </div>
      </div>
    </el-card>

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :span="14">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>{{ t('report.leaseRate.floorLeaseRateChart') }}</span>
            </div>
          </template>
          <div ref="barChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>{{ t('report.leaseRate.businessTypeLeaseRateChart') }}</span>
            </div>
          </template>
          <div ref="pieChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 明细表格 -->
    <el-card shadow="hover" class="table-card">
      <template #header>
        <div class="card-header">
          <span>{{ t('report.leaseRate.detailTable') }}</span>
        </div>
      </template>
      <vxe-toolbar ref="toolbarRef" export print custom>
        <template #tools>
          <el-button circle :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleFullscreen">
            <Minimize v-if="isFullscreen" :size="14" />
            <Maximize v-else :size="14" />
          </el-button>
        </template>
      </vxe-toolbar>
      <vxe-table
        ref="tableRef"
        :data="tableData"
        :export-config="{ types: ['csv', 'html'], modes: ['current', 'all'] }"
        :print-config="{}"
        show-footer
        :footer-method="footerMethod"
        :loading="loading"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" />
        <vxe-column field="name" :title="t('common.name')" min-width="140" />
        <vxe-column field="totalShops" :title="t('report.leaseRate.totalShops')" width="100" align="center" sortable />
        <vxe-column field="rentedShops" :title="t('report.leaseRate.leasedShops')" width="100" align="center" sortable />
        <vxe-column field="totalArea" :title="t('report.leaseRate.colTotalArea')" width="130" align="right" sortable>
          <template #default="{ row }">
            {{ formatArea(row.totalArea) }}
          </template>
        </vxe-column>
        <vxe-column field="rentedArea" :title="t('report.leaseRate.colLeasedArea')" width="130" align="right" sortable>
          <template #default="{ row }">
            {{ formatArea(row.rentedArea) }}
          </template>
        </vxe-column>
        <vxe-column field="vacantArea" :title="t('report.leaseRate.colVacantArea')" width="130" align="right" sortable>
          <template #default="{ row }">
            {{ formatArea(row.vacantArea) }}
          </template>
        </vxe-column>
        <vxe-column field="leaseRate" :title="t('report.leaseRate.colLeaseRate')" width="120" align="center" sortable>
          <template #default="{ row }">
            <span :class="getLeaseRateClass(row.leaseRate)">{{ formatPercent(row.leaseRate) }}</span>
          </template>
        </vxe-column>
      </vxe-table>
    </el-card>

    <!-- 空置铺位明细 -->
    <el-card shadow="hover" class="table-card" style="margin-top: 16px;">
      <template #header>
        <div class="card-header">
          <span>空置铺位明细</span>
          <el-tag type="info" size="small">共 {{ vacantTotal }} 个</el-tag>
        </div>
      </template>
      <vxe-toolbar ref="vacantToolbarRef" export print custom>
        <template #tools>
          <el-button circle :title="isVacantFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleVacantFullscreen">
            <Minimize v-if="isVacantFullscreen" :size="14" />
            <Maximize v-else :size="14" />
          </el-button>
        </template>
      </vxe-toolbar>
      <vxe-table
        ref="vacantTableRef"
        :data="vacantPageData"
        :export-config="{ types: ['csv', 'html'], modes: ['current', 'all'] }"
        :print-config="{}"
        stripe
        show-overflow="tooltip"
        :loading="loading"
        :height="vacantTableHeight"
      >
        <vxe-column type="seq" title="#" width="50" align="center" />
        <vxe-column field="shopCode" title="资产编号" width="160" />
        <vxe-column field="shopName" title="资产名称" min-width="140" />
        <vxe-column field="floorName" title="楼层" width="100" />
        <vxe-column field="businessTypeName" title="业态" width="100">
          <template #default="{ row }">{{ row.businessTypeName || '-' }}</template>
        </vxe-column>
        <vxe-column field="area" title="面积(m²)" width="110" align="right">
          <template #default="{ row }">{{ Number(row.area || 0).toFixed(2) }}</template>
        </vxe-column>
        <vxe-column field="rentableArea" title="可租面积(m²)" width="120" align="right">
          <template #default="{ row }">{{ Number(row.rentableArea || 0).toFixed(2) }}</template>
        </vxe-column>
      </vxe-table>
      <vxe-pager
        v-model:current-page="vacantPage.page"
        v-model:page-size="vacantPage.size"
        :total="vacantTotal"
        :page-sizes="[10, 20, 50, 100]"
        :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
        @page-change="handleVacantPageChange"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getLeaseRateAnalysis, getVacantShops } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'
import { ElMessage } from 'element-plus'
import ReportFilter from '@/components/ReportFilter/index.vue'

const { t } = useI18n()

// ======================== 状态 ========================

const loading = ref(false)
const isFullscreen = ref(false)

// 总览数据
const overview = reactive({
  totalLeasableArea: 0,
  leasedArea: 0,
  vacantArea: 0,
  overallLeaseRate: 0
})

// 空置铺位明细
const vacantShops = ref([])
const vacantTableRef = ref(null)
const vacantToolbarRef = ref(null)
const isVacantFullscreen = ref(false)
const vacantTableHeight = ref(400)
const vacantPage = reactive({ page: 1, size: 20 })
const vacantTotal = computed(() => vacantShops.value.length)
const vacantPageData = computed(() => {
  const start = (vacantPage.page - 1) * vacantPage.size
  return vacantShops.value.slice(start, start + vacantPage.size)
})

function handleVacantPageChange() {
  // 前端分页，computed 自动更新
}

function toggleVacantFullscreen() {
  isVacantFullscreen.value = !isVacantFullscreen.value
  vacantTableHeight.value = isVacantFullscreen.value ? window.innerHeight - 340 : 400
}

// 表格明细数据
const tableData = ref([])

// E4: 月度出租率趋势
const leaseRateTrends = ref([])

// 图表 DOM 引用
const barChartRef = ref(null)
const pieChartRef = ref(null)

// vxe-table 相关
const tableRef = ref(null)
const toolbarRef = ref(null)
const filterRef = ref(null)

// 图表实例
let barChart = null
let pieChart = null

// ======================== 数据加载 ========================

async function fetchData(params = {}) {
  loading.value = true
  try {
    const res = await getLeaseRateAnalysis(params)
    const data = res.data
    if (!data) return

    const byFloor = data.byFloor || []
    const byBiz = data.byBusinessType || []

    // 总览 - 从 byFloor 数据聚合计算
    const totalArea = byFloor.reduce((s, i) => s + Number(i.totalArea || 0), 0)
    const rentedArea = byFloor.reduce((s, i) => s + Number(i.rentedArea || 0), 0)
    overview.totalLeasableArea = totalArea
    overview.leasedArea = rentedArea
    overview.vacantArea = totalArea - rentedArea
    overview.overallLeaseRate = totalArea > 0 ? ((rentedArea / totalArea) * 100).toFixed(1) : 0

    // 明细列表 - 合并楼层和业态数据
    tableData.value = byFloor

    // E4: 月度出租率趋势
    leaseRateTrends.value = data.monthlyTrends || []

    // 图表数据
    nextTick(() => {
      renderBarChart(byFloor)
      renderPieChart(byBiz)
    })

    // 空置铺位明细
    try {
      const vacantRes = await getVacantShops(params)
      vacantShops.value = (vacantRes.data || vacantRes) || []
    } catch (e) {
      console.error('获取空置铺位明细失败:', e)
    }
  } catch (err) {
    console.error('获取出租率分析数据失败:', err)
  } finally {
    loading.value = false
  }
}

// ======================== 筛选 & 导出 ========================

const handleSearch = (params) => {
  vacantPage.page = 1
  fetchData(params)
}

function handleExport() {
  // 导出明细表格数据
  const data = tableData.value
  if (!data || data.length === 0) {
    ElMessage.warning('暂无数据可导出')
    return
  }
  const columns = [
    { key: 'name', title: '名称' },
    { key: 'totalShops', title: '总铺位' },
    { key: 'rentedShops', title: '已租铺位' },
    { key: 'totalArea', title: '总面积(㎡)' },
    { key: 'rentedArea', title: '已租面积(㎡)' },
    { key: 'vacantArea', title: '空置面积(㎡)' },
    { key: 'leaseRate', title: '出租率(%)' }
  ]
  exportToExcel(data, columns, '出租率分析')
  ElMessage.success('导出成功')
}

// ======================== 柱状图 - 楼层出租率 ========================

function renderBarChart(floorData) {
  if (!barChartRef.value) return
  if (barChartRef.value.clientWidth === 0 || barChartRef.value.clientHeight === 0) {
    setTimeout(() => renderBarChart(floorData), 100)
    return
  }

  if (!barChart) {
    barChart = echarts.init(barChartRef.value)
  }

  const names = floorData.map(item => item.name)
  const values = floorData.map(item => item.leaseRate)

  const isDark = document.documentElement.classList.contains('dark')
  const axisTextColor = isDark ? '#94A3B8' : '#606266'
  const labelColor = isDark ? '#E2E8F0' : '#303133'

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}: {c}%'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '12%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: names,
      axisLabel: { fontSize: 12, color: axisTextColor }
    },
    yAxis: {
      type: 'value',
      max: 100,
      axisLabel: {
        fontSize: 12,
        color: axisTextColor,
        formatter: '{value}%'
      },
      splitLine: { lineStyle: { color: isDark ? '#1E3048' : '#E4E7ED' } }
    },
    series: [
      {
        name: t('report.leaseRate.colLeaseRate'),
        type: 'bar',
        data: values,
        barMaxWidth: 40,
        itemStyle: {
          color: '#409EFF',
          borderRadius: [4, 4, 0, 0]
        },
        label: {
          show: true,
          position: 'top',
          formatter: '{c}%',
          fontSize: 11,
          color: labelColor
        },
        markLine: {
          silent: true,
          symbol: 'none',
          lineStyle: {
            color: '#F56C6C',
            type: 'dashed',
            width: 2
          },
          data: [
            {
              yAxis: 90,
              name: t('report.leaseRate.targetLine'),
              label: {
                formatter: '{b}: {c}%',
                position: 'insideEndTop',
                fontSize: 12,
                color: labelColor
              }
            }
          ]
        }
      }
    ]
  }

  barChart.setOption(option, true)
}

// ======================== 饼图 - 业态出租率 ========================

function renderPieChart(businessData) {
  if (!pieChartRef.value) return
  if (pieChartRef.value.clientWidth === 0 || pieChartRef.value.clientHeight === 0) {
    setTimeout(() => renderPieChart(businessData), 100)
    return
  }

  const isDark = document.documentElement.classList.contains('dark')

  if (!pieChart) {
    pieChart = echarts.init(pieChartRef.value)
  }

  const seriesData = businessData.map(item => ({
    name: item.name,
    value: item.leaseRate
  }))

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}%'
    },
    legend: {
      orient: 'horizontal',
      bottom: 0,
      itemWidth: 14,
      itemHeight: 14,
      textStyle: { fontSize: 12, color: isDark ? '#94A3B8' : '#606266' }
    },
    series: [
      {
        name: t('report.leaseRate.businessTypeLeaseRateChart'),
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        label: {
          show: true,
          formatter: '{b}\n{c}%',
          color: isDark ? '#E2E8F0' : '#303133'
        },
        labelLine: {
          show: true,
          lineStyle: {
            color: isDark ? '#1E3048' : '#DCDFE6'
          }
        },
        data: seriesData
      }
    ]
  }

  pieChart.setOption(option, true)
}

// ======================== 表格合计行 ========================

function footerMethod({ columns, data }) {
  return [
    columns.map((column, index) => {
      if (index === 0) return t('report.leaseRate.footerTotal')
      if (column.field === 'name') return ''
      if (column.field === 'totalShops') {
        return data.reduce((sum, row) => sum + Number(row.totalShops || 0), 0)
      }
      if (column.field === 'rentedShops') {
        return data.reduce((sum, row) => sum + Number(row.rentedShops || 0), 0)
      }
      if (column.field === 'totalArea') {
        const total = data.reduce((sum, row) => sum + Number(row.totalArea || 0), 0)
        return formatArea(total)
      }
      if (column.field === 'rentedArea') {
        const total = data.reduce((sum, row) => sum + Number(row.rentedArea || 0), 0)
        return formatArea(total)
      }
      if (column.field === 'vacantArea') {
        const total = data.reduce((sum, row) => sum + Number(row.vacantArea || 0), 0)
        return formatArea(total)
      }
      if (column.field === 'leaseRate') {
        const totalArea = data.reduce((sum, row) => sum + Number(row.totalArea || 0), 0)
        const rentedArea = data.reduce((sum, row) => sum + Number(row.rentedArea || 0), 0)
        return totalArea > 0 ? formatPercent(rentedArea / totalArea) : '-'
      }
      return ''
    })
  ]
}

// ======================== 工具函数 ========================

function formatArea(val) {
  if (val === null || val === undefined) return '-'
  return `${Number(val).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })} ㎡`
}

function formatPercent(rate) {
  if (rate === null || rate === undefined) return '-'
  const num = Number(rate)
  if (isNaN(num)) return '-'
  // 若后端返回 0~1 的小数则 *100，若返回 0~100 的百分值则直接使用
  const pct = num > 1 ? num : num * 100
  return `${pct.toFixed(1)}%`
}

function getLeaseRateClass(rate) {
  const num = Number(rate)
  if (isNaN(num)) return 'rate-low'
  const pct = num > 1 ? num : num * 100
  if (pct >= 90) return 'rate-high'
  if (pct >= 70) return 'rate-mid'
  return 'rate-low'
}

function toggleFullscreen() {
  isFullscreen.value = !isFullscreen.value
}

// ======================== resize 监听 ========================

function handleResize() {
  barChart?.resize()
  pieChart?.resize()
}

// ======================== 生命周期 ========================

onMounted(() => {
  fetchData()
  nextTick(() => {
    // 绑定工具栏到表格
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
    if (vacantTableRef.value && vacantToolbarRef.value) {
      vacantTableRef.value.connect(vacantToolbarRef.value)
    }
  })
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  barChart?.dispose()
  pieChart?.dispose()
  barChart = null
  pieChart = null
})
</script>

<style lang="scss" scoped>
.lease-rate-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: calc(100vh - 84px);
}

// 总览卡片
.overview-row {
  margin-bottom: 16px;
}

.stat-card {
  .stat-content {
    display: flex;
    align-items: center;
    padding: 8px 0;

    .stat-icon {
      width: 56px;
      height: 56px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 16px;
      flex-shrink: 0;
    }

    .stat-info {
      flex: 1;
      overflow: hidden;

      .stat-value {
        font-size: 22px;
        font-weight: 700;
        color: var(--text-primary);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;

        &.success { color: var(--success); }
        &.warning { color: var(--warning); }
        &.primary { color: var(--primary); }
      }

      .stat-label {
        font-size: 13px;
        color: var(--text-secondary);
        margin-top: 4px;
      }
    }
  }
}

// 图表区域
.chart-row {
  margin-bottom: 16px;
}

.chart-card {
  .card-header {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary);
  }

  .chart-container {
    height: 350px;
  }
}

// 表格区域
.table-card {
  .card-header {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary);
  }
}

// 出租率颜色
.rate-high {
  color: var(--success);
  font-weight: 600;
}

.rate-mid {
  color: var(--warning);
  font-weight: 600;
}

.rate-low {
  color: var(--danger);
  font-weight: 600;
}

.trend-row {
  display: flex; gap: 12px;
}
.trend-item {
  flex: 1; text-align: center; padding: 12px 8px; border-radius: 8px; background: var(--bg-section);
}
.trend-month { font-size: 12px; color: var(--text-secondary); margin-bottom: 4px; }
.trend-rate { font-size: 20px; font-weight: 700; }
.trend-change { font-size: 12px; margin-top: 4px; }
.trend-change.up { color: var(--success); }
.trend-change.down { color: var(--danger); }
</style>
