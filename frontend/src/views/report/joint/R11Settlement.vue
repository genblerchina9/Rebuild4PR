<template>
  <div class="r11-settlement-page">
    <ReportFilter ref="filterRef" show-date-range show-building date-type="daterange" date-label="日期" @search="handleSearch" @export="handleExport" />
    <!-- KPI cards -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="6" v-for="kpi in kpiCards" :key="kpi.label">
        <div class="kpi-card">
          <div class="kpi-label">{{ kpi.label }}</div>
          <div class="kpi-value">{{ kpi.value }}</div>
        </div>
      </el-col>
    </el-row>
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #tools>
        <el-button circle @click="toggleFullscreen">
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>
    <div class="table-container" v-loading="loading">
      <vxe-table ref="tableRef" :data="pageData" :export-config="exportConfig" :print-config="{}" border stripe show-overflow="tooltip" :height="tableHeight" show-footer :footer-method="footerMethod">
        <vxe-column type="seq" :title="t('common.seq')" width="55" align="center" />
        <vxe-column field="merchantName" title="商户名称" min-width="120" />
        <vxe-column field="period" title="结算周期" width="100" align="center" />
        <vxe-column field="salesAmount" title="销售额" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.salesAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="commissionAmount" title="佣金金额" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.commissionAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="settledAmount" title="已结算金额" width="130" align="right">
          <template #default="{ row }">{{ formatMoney(row.settledAmount) }}</template>
        </vxe-column>
        <vxe-column field="unsettledAmount" title="未结算金额" width="130" align="right">
          <template #default="{ row }"><span :class="{ 'amount-danger': row.unsettledAmount > 0 }">{{ formatMoney(row.unsettledAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="status" title="结算状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </vxe-column>
      </vxe-table>
    </div>
    <vxe-pager v-model:current-page="queryParams.page" v-model:page-size="queryParams.size" :total="allData.length" :page-sizes="[10, 20, 50, 100]" :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']" @page-change="handlePageChange" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getR11Settlement } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const allData = ref([])
const queryParams = ref({ page: 1, size: 20 })

const kpiCards = ref([
  { label: '总销售额', value: '-' },
  { label: '总佣金金额', value: '-' },
  { label: '已结算金额', value: '-' },
  { label: '未结算金额', value: '-' }
])

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return allData.value.slice(start, start + queryParams.value.size)
})

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const formatMoney = (a) => {
  if (a == null) return '-'
  return Number(a).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const getStatusType = (status) => {
  if (status === '已结算' || status === 'SETTLED') return 'success'
  if (status === '部分结算' || status === 'PARTIAL') return 'warning'
  if (status === '未结算' || status === 'UNSETTLED') return 'danger'
  return 'info'
}

const footerMethod = () => {
  if (!allData.value.length) return []
  const fields = ['salesAmount', 'commissionAmount', 'settledAmount', 'unsettledAmount']
  const sums = fields.map(f => formatMoney(allData.value.reduce((s, r) => s + (Number(r[f]) || 0), 0)))
  return [['合计', '', '', sums[0], sums[1], sums[2], sums[3], '']]
}

const updateKpiCards = () => {
  if (!allData.value.length) {
    kpiCards.value = [
      { label: '总销售额', value: '-' },
      { label: '总佣金金额', value: '-' },
      { label: '已结算金额', value: '-' },
      { label: '未结算金额', value: '-' }
    ]
    return
  }
  const totalSales = allData.value.reduce((s, r) => s + (Number(r.salesAmount) || 0), 0)
  const totalCommission = allData.value.reduce((s, r) => s + (Number(r.commissionAmount) || 0), 0)
  const totalSettled = allData.value.reduce((s, r) => s + (Number(r.settledAmount) || 0), 0)
  const totalUnsettled = allData.value.reduce((s, r) => s + (Number(r.unsettledAmount) || 0), 0)
  kpiCards.value = [
    { label: '总销售额', value: formatMoney(totalSales) },
    { label: '总佣金金额', value: formatMoney(totalCommission) },
    { label: '已结算金额', value: formatMoney(totalSettled) },
    { label: '未结算金额', value: formatMoney(totalUnsettled) }
  ]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.startDate) req.startDate = params.startDate
    if (params.endDate) req.endDate = params.endDate
    if (params.buildingId) req.buildingId = params.buildingId
    const res = await getR11Settlement(req)
    if (res.code === 200) {
      allData.value = res.data?.records || []
      queryParams.value.page = 1
      updateKpiCards()
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleSearch = (params) => {
  queryParams.value.page = 1
  loadData(params)
}

const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'merchantName', title: '商户名称' },
    { key: 'period', title: '结算周期' },
    { key: 'salesAmount', title: '销售额' },
    { key: 'commissionAmount', title: '佣金金额' },
    { key: 'settledAmount', title: '已结算金额' },
    { key: 'unsettledAmount', title: '未结算金额' },
    { key: 'status', title: '结算状态' }
  ]
  exportToExcel(allData.value, columns, '月结算款监控')
}

const handlePageChange = () => {}
const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  tableHeight.value = isFullscreen.value ? window.innerHeight - 380 : 500
}

onMounted(() => {
  nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) })
  loadData()
})
</script>

<style lang="scss" scoped>
.r11-settlement-page {
  padding: 16px;
  background: var(--bg-section);

  .kpi-row {
    margin-bottom: 16px;
  }

  .kpi-card {
    padding: 16px 20px;
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    text-align: center;

    .kpi-label {
      font-size: 13px;
      color: var(--text-secondary);
      margin-bottom: 8px;
    }

    .kpi-value {
      font-size: 22px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .amount { font-weight: 500; }
    .amount-danger { color: var(--danger); font-weight: 600; }
  }
}
</style>
