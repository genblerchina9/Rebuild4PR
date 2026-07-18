<template>
  <div class="r16-purchase-detail-page" v-loading="loading">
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
        <el-table-column prop="inboundNo" label="入库单号" width="140" align="center" />
        <el-table-column prop="supplierName" label="供应商名称" min-width="130" show-overflow-tooltip />
        <el-table-column prop="skuCode" label="SKU编码" width="130" align="center" />
        <el-table-column prop="skuName" label="SKU名称" min-width="130" show-overflow-tooltip />
        <el-table-column prop="qty" label="数量" width="80" align="right" />
        <el-table-column prop="unitCost" label="单价" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.unitCost) }}</template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="inboundDate" label="入库日期" width="110" align="center" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.status != null" :type="statusTagType(row.status)" size="small">
              {{ statusLabel(row.status) }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getR16PurchaseDetail } from '@/api/report/index'

const { t } = useI18n()
const loading = ref(false)
const tableData = ref([])
const filterRef = ref(null)

function formatMoney(val) {
  if (val == null) return '--'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const statusMap = {
  0: { label: '待入库', type: 'info' },
  1: { label: '已入库', type: 'success' },
  2: { label: '已取消', type: 'danger' }
}

function statusLabel(status) {
  return statusMap[status]?.label || '未知'
}

function statusTagType(status) {
  return statusMap[status]?.type || 'info'
}

async function handleSearch(params) {
  loading.value = true
  try {
    const res = await getR16PurchaseDetail(params)
    if (res.code === 200 && res.data) {
      tableData.value = res.data.records || res.data || []
    }
  } catch (e) {
    console.error('获取自营采购明细失败', e)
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
.r16-purchase-detail-page {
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
