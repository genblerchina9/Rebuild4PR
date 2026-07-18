<template>
  <div class="r2-monthly-page" v-loading="loading">
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      date-type="monthrange"
      date-label="统计月份"
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI cards row -->
    <el-row :gutter="12" class="kpi-row">
      <el-col :span="6" v-for="kpi in kpiCards" :key="kpi.label">
        <div class="kpi-card">
          <div class="kpi-icon" :style="{ background: kpi.iconBg, color: kpi.iconColor }">
            <Icon :name="kpi.icon" :size="20" />
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ kpi.label }}</div>
            <div class="kpi-value">{{ kpi.value }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- Data table -->
    <div class="table-card">
      <el-table :data="tableData" size="small" stripe max-height="500">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="period" label="月份" width="100" align="center" />
        <el-table-column prop="salesAmount" label="销售额" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column prop="netSalesAmount" label="净销售额" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.netSalesAmount) }}</template>
        </el-table-column>
        <el-table-column prop="orderCount" label="订单数" width="100" align="center" />
        <el-table-column prop="avgUnitPrice" label="客单价" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.avgUnitPrice) }}</template>
        </el-table-column>
        <el-table-column prop="grossProfit" label="毛利" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.grossProfit) }}</template>
        </el-table-column>
        <el-table-column prop="grossProfitMargin" label="毛利率" width="100" align="center">
          <template #default="{ row }">{{ row.grossProfitMargin != null ? row.grossProfitMargin.toFixed(1) + '%' : '--' }}</template>
        </el-table-column>
        <el-table-column prop="momRate" label="环比增长" width="110" align="center">
          <template #default="{ row }">
            <span v-if="row.momRate != null" :class="{ 'growth-up': row.momRate > 0, 'growth-down': row.momRate < 0 }">
              {{ row.momRate > 0 ? '+' : '' }}{{ Number(row.momRate).toFixed(1) }}%
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="yoyRate" label="同比增长" width="110" align="center">
          <template #default="{ row }">
            <span v-if="row.yoyRate != null" :class="{ 'growth-up': row.yoyRate > 0, 'growth-down': row.yoyRate < 0 }">
              {{ row.yoyRate > 0 ? '+' : '' }}{{ Number(row.yoyRate).toFixed(1) }}%
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'
import { getR2Monthly } from '@/api/report/index'

const { t } = useI18n()
const loading = ref(false)
const filterRef = ref(null)
const tableData = ref([])
const allRecords = ref([])

const summary = computed(() => {
  const data = allRecords.value
  if (!data.length) return { totalSales: 0, totalOrders: 0, avgUnitPrice: 0, totalNetSales: 0 }
  const totalSales = data.reduce((s, r) => s + (Number(r.salesAmount) || 0), 0)
  const totalOrders = data.reduce((s, r) => s + (Number(r.orderCount) || 0), 0)
  const totalNetSales = data.reduce((s, r) => s + (Number(r.netSalesAmount) || 0), 0)
  return { totalSales, totalOrders, avgUnitPrice: totalOrders > 0 ? totalNetSales / totalOrders : 0, totalNetSales }
})

const kpiCards = computed(() => [
  { label: '总销售额', value: formatMoney(summary.value.totalSales), icon: 'DollarSign', iconBg: 'rgba(64,158,255,0.1)', iconColor: '#409EFF' },
  { label: '总订单数', value: summary.value.totalOrders || '-', icon: 'BarChart3', iconBg: 'rgba(103,194,58,0.1)', iconColor: '#67C23A' },
  { label: '平均客单价', value: formatMoney(summary.value.avgUnitPrice), icon: 'TrendingUp', iconBg: 'rgba(230,162,60,0.1)', iconColor: '#E6A23C' },
  { label: '净销售额', value: formatMoney(summary.value.totalNetSales), icon: 'CalendarRange', iconBg: 'rgba(144,147,153,0.1)', iconColor: '#909399' }
])

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR2Monthly(params)
    if (res.code === 200 && res.data) {
      allRecords.value = res.data.records || res.data || []
      tableData.value = allRecords.value
    }
  } catch (e) {
    console.error('获取销售月报失败', e)
  } finally {
    loading.value = false
  }
}

function handleExport() {
  // TODO: export
}

onMounted(() => {
  handleSearch({})
})
</script>

<style lang="scss" scoped>
.r2-monthly-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .kpi-row {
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
      }

      .kpi-content {
        flex: 1;
        min-width: 0;
        .kpi-label { font-size: 13px; color: var(--text-secondary); margin-bottom: 6px; }
        .kpi-value { font-size: 20px; font-weight: 700; color: var(--text-primary); }
      }
    }
  }

  .table-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;
  }

  .growth-up { color: var(--success); font-weight: 600; }
  .growth-down { color: var(--danger); font-weight: 600; }
}
</style>
