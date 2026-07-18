<template>
  <div class="r14-stock-detail-page" v-loading="loading">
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
        <el-table-column prop="warehouseName" label="仓库名称" min-width="120" show-overflow-tooltip />
        <el-table-column prop="skuCode" label="SKU编码" width="130" align="center" />
        <el-table-column prop="skuName" label="SKU名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="batchNo" label="批次号" width="130" align="center" />
        <el-table-column prop="remainingQty" label="剩余数量" width="100" align="right" />
        <el-table-column prop="unitCost" label="单位成本" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.unitCost) }}</template>
        </el-table-column>
        <el-table-column prop="inboundDate" label="入库日期" width="110" align="center" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getR14StockDetail } from '@/api/report/index'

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
    const res = await getR14StockDetail(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
    }
  } catch (e) {
    console.error('获取自营库存明细失败', e)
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
.r14-stock-detail-page {
  padding: 16px;
  background: var(--bg-section);
  min-height: 100%;

  .table-card {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    padding: 16px;
  }
}
</style>
