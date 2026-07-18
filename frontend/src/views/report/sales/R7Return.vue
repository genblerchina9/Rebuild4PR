<template>
  <div class="r7-return-page" v-loading="loading">
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      date-type="daterange"
      date-label="日期"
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
        <el-table-column prop="date" label="日期" width="110" align="center" />
        <el-table-column prop="returnCount" label="退货数" width="100" align="center" />
        <el-table-column prop="returnAmount" label="退货金额" min-width="130" align="right">
          <template #default="{ row }">{{ formatMoney(row.returnAmount) }}</template>
        </el-table-column>
        <el-table-column prop="returnRate" label="退货率" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.returnRate != null" :class="{ 'rate-high': row.returnRate > 10 }">
              {{ Number(row.returnRate).toFixed(1) }}%
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="topReason" label="主要原因" min-width="120" show-overflow-tooltip />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'
import { getR7Return } from '@/api/report/index'

const { t } = useI18n()
const loading = ref(false)
const filterRef = ref(null)
const tableData = ref([])
const summary = ref({ totalReturnCount: 0, totalReturnAmount: 0, avgReturnRate: 0, topReason: '--' })

const kpiCards = computed(() => [
  { label: '总退货数', value: summary.value.totalReturnCount || '-', icon: 'Undo2', iconBg: 'rgba(245,108,108,0.1)', iconColor: '#F56C6C' },
  { label: '总退货金额', value: formatMoney(summary.value.totalReturnAmount), icon: 'DollarSign', iconBg: 'rgba(64,158,255,0.1)', iconColor: '#409EFF' },
  { label: '平均退货率', value: summary.value.avgReturnRate != null ? Number(summary.value.avgReturnRate).toFixed(1) + '%' : '--', icon: 'BarChart3', iconBg: 'rgba(230,162,60,0.1)', iconColor: '#E6A23C' },
  { label: '主要退货原因', value: summary.value.topReason || '--', icon: 'FileSearch', iconBg: 'rgba(144,147,153,0.1)', iconColor: '#909399' }
])

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR7Return(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
      if (res.data.summary) {
        summary.value = res.data.summary
      }
    }
  } catch (e) {
    console.error('获取退货分析失败', e)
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
.r7-return-page {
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

  .rate-high { color: var(--danger); font-weight: 600; }
}
</style>
