<template>
  <div class="r20-page" v-loading="loading">
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      date-type="daterange"
      date-label="日期"
      @search="handleSearch"
      @export="handleExport"
    />

    <!-- KPI cards -->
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
        <el-table-column prop="period" label="期间" width="120" align="center" />
        <el-table-column prop="businessTypeName" label="经营模式" width="120" align="center" />
        <el-table-column prop="salesAmount" label="销售额" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column prop="netAmount" label="净额" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.netAmount) }}</template>
        </el-table-column>
        <el-table-column prop="costAmount" label="成本" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.costAmount) }}</template>
        </el-table-column>
        <el-table-column prop="grossProfit" label="毛利" min-width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.grossProfit) }}</template>
        </el-table-column>
        <el-table-column prop="transactionCount" label="交易笔数" width="100" align="center" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'
import { getR20SalesComparison } from '@/api/report/index'

const { t } = useI18n()
const loading = ref(false)
const tableData = ref([])
const summary = ref({ totalSales: 0, totalNet: 0, totalGrossProfit: 0, totalTransactions: 0 })
const filterRef = ref(null)

const kpiCards = computed(() => [
  { label: '总销售额', value: formatMoney(summary.value.totalSales), icon: 'DollarSign', iconBg: 'rgba(64,158,255,0.1)', iconColor: '#409EFF' },
  { label: '总净额', value: formatMoney(summary.value.totalNet), icon: 'Wallet', iconBg: 'rgba(103,194,58,0.1)', iconColor: '#67C23A' },
  { label: '总毛利', value: formatMoney(summary.value.totalGrossProfit), icon: 'TrendingUp', iconBg: 'rgba(230,162,60,0.1)', iconColor: '#E6A23C' },
  { label: '总交易笔数', value: summary.value.totalTransactions || '-', icon: 'Receipt', iconBg: 'rgba(144,147,153,0.1)', iconColor: '#909399' }
])

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR20SalesComparison(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
      if (res.data.summary) {
        summary.value = res.data.summary
      }
    }
  } catch (e) {
    console.error('获取商场总销售对比失败', e)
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
.r20-page {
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
}
</style>
