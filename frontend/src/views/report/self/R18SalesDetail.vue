<template>
  <div class="r18-sales-detail-page" v-loading="loading">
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
        <el-table-column prop="orderNo" label="订单号" width="150" align="center" />
        <el-table-column prop="skuCode" label="SKU编码" width="130" align="center" />
        <el-table-column prop="skuName" label="SKU名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="qty" label="数量" width="80" align="right" />
        <el-table-column prop="unitPrice" label="单价" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="cost" label="成本" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.cost) }}</template>
        </el-table-column>
        <el-table-column prop="grossProfit" label="毛利润" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.grossProfit) }}</template>
        </el-table-column>
        <el-table-column prop="saleDate" label="销售日期" width="110" align="center" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getR18SalesDetail } from '@/api/report/index'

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
    const res = await getR18SalesDetail(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
    }
  } catch (e) {
    console.error('获取自营销售明细失败', e)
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
.r18-sales-detail-page {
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
