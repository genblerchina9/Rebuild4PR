<template>
  <div class="r4-ranking-page" v-loading="loading">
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
        <el-table-column prop="rank" label="排名" width="70" align="center">
          <template #default="{ row }">
            <span v-if="row.rank <= 3" class="rank-badge" :class="'rank-' + row.rank">{{ row.rank }}</span>
            <span v-else>{{ row.rank }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="dimensionName" label="名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="salesAmount" label="销售额" min-width="130" align="right" sortable>
          <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column prop="salesQty" label="销量" width="100" align="center" sortable />
        <el-table-column prop="avgUnitPrice" label="客单价" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.avgUnitPrice) }}</template>
        </el-table-column>
        <el-table-column prop="contribution" label="贡献占比" width="110" align="center">
          <template #default="{ row }">{{ row.contribution != null ? row.contribution.toFixed(1) + '%' : '--' }}</template>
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
import { getR4Ranking } from '@/api/report/index'

const { t } = useI18n()
const loading = ref(false)
const filterRef = ref(null)
const tableData = ref([])
const allRecords = ref([])

const summary = computed(() => {
  const data = allRecords.value
  if (!data.length) return { totalSalesAmount: 0, totalSalesQty: 0, shopCount: 0, topSales: 0 }
  const totalSalesAmount = data.reduce((s, r) => s + (Number(r.salesAmount) || 0), 0)
  const totalSalesQty = data.reduce((s, r) => s + (Number(r.salesQty) || 0), 0)
  const topSales = data.length > 0 ? Number(data[0].salesAmount) || 0 : 0
  return { totalSalesAmount, totalSalesQty, shopCount: data.length, topSales }
})

const kpiCards = computed(() => [
  { label: '总销售额', value: formatMoney(summary.value.totalSalesAmount), icon: 'DollarSign', iconBg: 'rgba(64,158,255,0.1)', iconColor: '#409EFF' },
  { label: '总销量', value: summary.value.totalSalesQty || '-', icon: 'BarChart3', iconBg: 'rgba(103,194,58,0.1)', iconColor: '#67C23A' },
  { label: '上榜数', value: summary.value.shopCount || '-', icon: 'Trophy', iconBg: 'rgba(230,162,60,0.1)', iconColor: '#E6A23C' },
  { label: '冠军销售额', value: formatMoney(summary.value.topSales), icon: 'TrendingUp', iconBg: 'rgba(245,108,108,0.1)', iconColor: '#F56C6C' }
])

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR4Ranking(params)
    if (res.code === 200 && res.data) {
      allRecords.value = res.data.records || res.data || []
      tableData.value = allRecords.value
    }
  } catch (e) {
    console.error('获取销售排行失败', e)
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
.r4-ranking-page {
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

  .rank-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border-radius: 50%;
    font-size: 12px;
    font-weight: 700;
    color: #fff;

    &.rank-1 { background: linear-gradient(135deg, #FFD700, #FFA500); }
    &.rank-2 { background: linear-gradient(135deg, #C0C0C0, #A0A0A0); }
    &.rank-3 { background: linear-gradient(135deg, #CD7F32, #A0522D); }
  }
}
</style>
