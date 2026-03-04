<template>
  <div class="lease-rate-page">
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
            <div class="stat-icon" style="background-color: #67C23A">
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
            <div class="stat-icon" style="background-color: #E6A23C">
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
            <div class="stat-icon" style="background-color: #F56C6C">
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
        :export-config="{ types: ['xlsx', 'csv', 'html'], modes: ['current', 'all'] }"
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
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import * as echarts from 'echarts'
import { getLeaseRateAnalysis } from '@/api/report/index'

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

// 表格明细数据
const tableData = ref([])

// 图表 DOM 引用
const barChartRef = ref(null)
const pieChartRef = ref(null)

// vxe-table 相关
const tableRef = ref(null)
const toolbarRef = ref(null)

// 图表实例
let barChart = null
let pieChart = null

// ======================== 数据加载 ========================

async function fetchData() {
  loading.value = true
  try {
    const res = await getLeaseRateAnalysis()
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

    // 图表数据
    nextTick(() => {
      renderBarChart(byFloor)
      renderPieChart(byBiz)
    })
  } catch (err) {
    console.error('获取出租率分析数据失败:', err)
  } finally {
    loading.value = false
  }
}

// ======================== 柱状图 - 楼层出租率 ========================

function renderBarChart(floorData) {
  if (!barChartRef.value) return

  if (!barChart) {
    barChart = echarts.init(barChartRef.value)
  }

  const names = floorData.map(item => item.name)
  const values = floorData.map(item => item.leaseRate)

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
      axisLabel: { fontSize: 12 }
    },
    yAxis: {
      type: 'value',
      max: 100,
      axisLabel: {
        fontSize: 12,
        formatter: '{value}%'
      }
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
          fontSize: 11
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
                color: '#F56C6C'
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
      textStyle: { fontSize: 12 }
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
          formatter: '{b}\n{c}%'
        },
        labelLine: {
          show: true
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
  // 若后端返回 0~1 的小数则 *100，若返回 0~100 的百分值则直接使用
  const pct = rate > 1 ? rate : rate * 100
  return `${pct.toFixed(1)}%`
}

function getLeaseRateClass(rate) {
  const pct = rate > 1 ? rate : rate * 100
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

        &.success { color: #67C23A; }
        &.warning { color: #E6A23C; }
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
  color: #67C23A;
  font-weight: 600;
}

.rate-mid {
  color: #E6A23C;
  font-weight: 600;
}

.rate-low {
  color: #F56C6C;
  font-weight: 600;
}
</style>
