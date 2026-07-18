<template>
  <div class="r12-dashboard-page">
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
        <vxe-column field="brandName" title="品牌名称" min-width="100" />
        <vxe-column field="totalSales" title="总销售额" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.totalSales) }}</span></template>
        </vxe-column>
        <vxe-column field="totalCommission" title="总佣金" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.totalCommission) }}</span></template>
        </vxe-column>
        <vxe-column field="orderCount" title="订单数" width="90" align="center" />
        <vxe-column field="avgOrderAmount" title="客单价" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.avgOrderAmount) }}</template>
        </vxe-column>
        <vxe-column field="status" title="经营状态" width="90" align="center">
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
import { getR12Dashboard } from '@/api/report/index'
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
  { label: '商户总数', value: '-' },
  { label: '总销售额', value: '-' },
  { label: '总佣金收入', value: '-' },
  { label: '平均客单价', value: '-' }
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
  if (status === '正常' || status === 'NORMAL') return 'success'
  if (status === '预警' || status === 'WARNING') return 'warning'
  if (status === '异常' || status === 'ABNORMAL') return 'danger'
  return 'info'
}

const footerMethod = () => {
  if (!allData.value.length) return []
  const totalSales = allData.value.reduce((s, r) => s + (Number(r.totalSales) || 0), 0)
  const totalCommission = allData.value.reduce((s, r) => s + (Number(r.totalCommission) || 0), 0)
  const totalOrders = allData.value.reduce((s, r) => s + (Number(r.orderCount) || 0), 0)
  const avgOrder = totalOrders > 0 ? totalSales / totalOrders : 0
  return [['合计', '', '', formatMoney(totalSales), formatMoney(totalCommission), totalOrders, formatMoney(avgOrder), '']]
}

const updateKpiCards = () => {
  if (!allData.value.length) {
    kpiCards.value = [
      { label: '商户总数', value: '-' },
      { label: '总销售额', value: '-' },
      { label: '总佣金收入', value: '-' },
      { label: '平均客单价', value: '-' }
    ]
    return
  }
  const merchantCount = allData.value.length
  const totalSales = allData.value.reduce((s, r) => s + (Number(r.totalSales) || 0), 0)
  const totalCommission = allData.value.reduce((s, r) => s + (Number(r.totalCommission) || 0), 0)
  const totalOrders = allData.value.reduce((s, r) => s + (Number(r.orderCount) || 0), 0)
  const avgOrder = totalOrders > 0 ? totalSales / totalOrders : 0
  kpiCards.value = [
    { label: '商户总数', value: merchantCount },
    { label: '总销售额', value: formatMoney(totalSales) },
    { label: '总佣金收入', value: formatMoney(totalCommission) },
    { label: '平均客单价', value: formatMoney(avgOrder) }
  ]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.startDate) req.startDate = params.startDate
    if (params.endDate) req.endDate = params.endDate
    if (params.buildingId) req.buildingId = params.buildingId
    const res = await getR12Dashboard(req)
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
    { key: 'brandName', title: '品牌名称' },
    { key: 'totalSales', title: '总销售额' },
    { key: 'totalCommission', title: '总佣金' },
    { key: 'orderCount', title: '订单数' },
    { key: 'avgOrderAmount', title: '客单价' },
    { key: 'status', title: '经营状态' }
  ]
  exportToExcel(allData.value, columns, '商户经营驾驶舱')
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
.r12-dashboard-page {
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
  }
}
</style>
