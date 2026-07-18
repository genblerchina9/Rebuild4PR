<template>
  <div class="r21-page" v-loading="loading">
    <ReportFilter
      ref="filterRef"
      show-date-range
      date-type="monthrange"
      date-label="统计月份"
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
        <el-table-column prop="businessTypeName" label="经营模式" min-width="120" align="center" />
        <el-table-column prop="amount" label="金额" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="percentage" label="占比 (%)" min-width="100" align="center">
          <template #default="{ row }">{{ row.percentage != null ? Number(row.percentage).toFixed(1) + '%' : '--' }}</template>
        </el-table-column>
        <el-table-column prop="shopCount" label="铺位数量" min-width="100" align="center" />
        <el-table-column prop="shopArea" label="铺位面积 (m²)" min-width="130" align="right">
          <template #default="{ row }">{{ formatNum(row.shopArea) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import Icon from '@/components/Icon/index.vue'
import { getR21BusinessStructure } from '@/api/report/index'

const loading = ref(false)
const tableData = ref([])
const filterRef = ref(null)

const summary = computed(() => {
  const data = tableData.value
  return {
    totalAmount: data.reduce((s, r) => s + Number(r.amount || 0), 0),
    totalShops: data.reduce((s, r) => s + Number(r.shopCount || 0), 0),
    totalArea: data.reduce((s, r) => s + Number(r.shopArea || 0), 0)
  }
})

const kpiCards = computed(() => [
  { label: '总金额', value: formatMoney(summary.value.totalAmount), icon: 'DollarSign', iconBg: 'rgba(64,158,255,0.1)', iconColor: '#409EFF' },
  { label: '总铺位数', value: summary.value.totalShops || '-', icon: 'Store', iconBg: 'rgba(103,194,58,0.1)', iconColor: '#67C23A' },
  { label: '总面积 (m²)', value: formatNum(summary.value.totalArea), icon: 'Maximize', iconBg: 'rgba(230,162,60,0.1)', iconColor: '#E6A23C' },
  { label: '经营模式', value: tableData.value.length || '-', icon: 'Layers', iconBg: 'rgba(144,147,153,0.1)', iconColor: '#909399' }
])

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatNum(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR21BusinessStructure(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
    }
  } catch (e) {
    console.error('获取业务结构占比失败', e)
  } finally {
    loading.value = false
  }
}

function handleExport() {}

onMounted(() => {
  handleSearch({})
})
</script>

<style lang="scss" scoped>
.r21-page {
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
