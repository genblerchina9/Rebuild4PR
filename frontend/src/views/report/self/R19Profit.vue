<template>
  <div class="r19-profit-page" v-loading="loading">
    <ReportFilter
      ref="filterRef"
      show-date-range
      show-building
      date-type="daterange"
      date-label="日期"
      @search="handleSearch"
      @export="handleExport"
    />
    <div class="table-card">
      <el-table :data="tableData" size="small" stripe max-height="500">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="period" label="统计周期" min-width="120" align="center" />
        <el-table-column prop="salesAmount" label="销售收入" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column prop="costAmount" label="成本金额" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.costAmount) }}</template>
        </el-table-column>
        <el-table-column prop="grossProfit" label="毛利润" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.grossProfit) }}</template>
        </el-table-column>
        <el-table-column prop="grossMargin" label="毛利率" min-width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.grossMargin != null" :class="{ 'profit-up': row.grossMargin > 0, 'profit-down': row.grossMargin < 0 }">
              {{ Number(row.grossMargin).toFixed(1) }}%
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="returnAmount" label="退货金额" min-width="130" align="right">
          <template #default="{ row }">{{ formatMoney(row.returnAmount) }}</template>
        </el-table-column>
        <el-table-column prop="netProfit" label="净利润" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.netProfit) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getR19Profit } from '@/api/report/index'

const { t } = useI18n()
const loading = ref(false)
const tableData = ref([])
const filterRef = ref(null)

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR19Profit(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
    }
  } catch (e) {
    console.error('获取自营毛利分析失败', e)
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
.r19-profit-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .table-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;
  }

  .profit-up { color: var(--success); font-weight: 600; }
  .profit-down { color: var(--danger); font-weight: 600; }
}
</style>
