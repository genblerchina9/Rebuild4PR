<template>
  <div class="r17-sales-page" v-loading="loading">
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
        <el-table-column prop="totalSales" label="销售额" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.totalSales) }}</template>
        </el-table-column>
        <el-table-column prop="totalCost" label="销售成本" min-width="140" align="right">
          <template #default="{ row }">{{ formatMoney(row.totalCost) }}</template>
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
        <el-table-column prop="orderCount" label="订单数" min-width="100" align="right" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getR17Sales } from '@/api/report/index'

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
    const res = await getR17Sales(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
    }
  } catch (e) {
    console.error('获取自营销售分析失败', e)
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
.r17-sales-page {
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
