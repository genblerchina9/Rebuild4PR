<template>
  <div class="r5-structure-page" v-loading="loading">
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      show-biz-type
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
        <el-table-column prop="categoryName" label="品类" min-width="120" show-overflow-tooltip />
        <el-table-column prop="floorName" label="楼层" width="100" show-overflow-tooltip />
        <el-table-column prop="salesAmount" label="销售额" min-width="130" align="right" sortable>
          <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column prop="salesProportion" label="占比" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.salesProportion != null">{{ Number(row.salesProportion).toFixed(1) }}%</span>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column prop="merchantCount" label="商户数" width="100" align="center" />
        <el-table-column prop="sqmEfficiency" label="坪效" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.sqmEfficiency) }}</template>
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
import { getR5Structure } from '@/api/report/index'

const { t } = useI18n()
const loading = ref(false)
const filterRef = ref(null)
const tableData = ref([])
const allRecords = ref([])

const summary = computed(() => {
  const data = allRecords.value
  if (!data.length) return { totalSalesAmount: 0, categoryCount: 0, topCategory: '--', topCategorySales: 0 }
  const totalSalesAmount = data.reduce((s, r) => s + (Number(r.salesAmount) || 0), 0)
  const sorted = [...data].sort((a, b) => (Number(b.salesAmount) || 0) - (Number(a.salesAmount) || 0))
  return {
    totalSalesAmount,
    categoryCount: data.length,
    topCategory: sorted[0]?.categoryName || '--',
    topCategorySales: Number(sorted[0]?.salesAmount) || 0
  }
})

const kpiCards = computed(() => [
  { label: '总销售额', value: formatMoney(summary.value.totalSalesAmount), icon: 'DollarSign', iconBg: 'rgba(64,158,255,0.1)', iconColor: '#409EFF' },
  { label: '品类数量', value: summary.value.categoryCount || '-', icon: 'PieChart', iconBg: 'rgba(103,194,58,0.1)', iconColor: '#67C23A' },
  { label: '主导品类', value: summary.value.topCategory || '--', icon: 'BarChart3', iconBg: 'rgba(230,162,60,0.1)', iconColor: '#E6A23C' },
  { label: '主导品类销售额', value: formatMoney(summary.value.topCategorySales), icon: 'TrendingUp', iconBg: 'rgba(144,147,153,0.1)', iconColor: '#909399' }
])

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR5Structure(params)
    if (res.code === 200 && res.data) {
      allRecords.value = res.data.records || res.data || []
      tableData.value = allRecords.value
    }
  } catch (e) {
    console.error('获取销售结构失败', e)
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
.r5-structure-page {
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
