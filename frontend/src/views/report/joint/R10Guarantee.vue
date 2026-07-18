<template>
  <div class="r10-guarantee-page">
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
        <vxe-column field="guaranteeType" title="保底类型" width="110" align="center" />
        <vxe-column field="guaranteeAmount" title="保底金额" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.guaranteeAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="startDate" title="生效日期" width="110" align="center" />
        <vxe-column field="endDate" title="到期日期" width="110" align="center" />
        <vxe-column field="status" title="状态" width="90" align="center">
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
import { getR10Guarantee } from '@/api/report/index'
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
  { label: '保底总数', value: '-' },
  { label: '保底总金额', value: '-' },
  { label: '即将到期', value: '-' },
  { label: '已过期', value: '-' }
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
  if (status === '有效' || status === 'ACTIVE') return 'success'
  if (status === '即将到期' || status === 'EXPIRING') return 'warning'
  if (status === '已过期' || status === 'EXPIRED') return 'danger'
  return 'info'
}

const footerMethod = () => {
  if (!allData.value.length) return []
  const totalAmount = allData.value.reduce((s, r) => s + (Number(r.guaranteeAmount) || 0), 0)
  return [['合计', '', '', formatMoney(totalAmount), '', '', '']]
}

const updateKpiCards = () => {
  if (!allData.value.length) {
    kpiCards.value = [
      { label: '保底总数', value: '-' },
      { label: '保底总金额', value: '-' },
      { label: '即将到期', value: '-' },
      { label: '已过期', value: '-' }
    ]
    return
  }
  const total = allData.value.length
  const totalAmount = allData.value.reduce((s, r) => s + (Number(r.guaranteeAmount) || 0), 0)
  const expiring = allData.value.filter(r => r.status === '即将到期' || r.status === 'EXPIRING').length
  const expired = allData.value.filter(r => r.status === '已过期' || r.status === 'EXPIRED').length
  kpiCards.value = [
    { label: '保底总数', value: total },
    { label: '保底总金额', value: formatMoney(totalAmount) },
    { label: '即将到期', value: expiring },
    { label: '已过期', value: expired }
  ]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.startDate) req.startDate = params.startDate
    if (params.endDate) req.endDate = params.endDate
    if (params.buildingId) req.buildingId = params.buildingId
    const res = await getR10Guarantee(req)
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
    { key: 'guaranteeType', title: '保底类型' },
    { key: 'guaranteeAmount', title: '保底金额' },
    { key: 'startDate', title: '生效日期' },
    { key: 'endDate', title: '到期日期' },
    { key: 'status', title: '状态' }
  ]
  exportToExcel(allData.value, columns, '保底执行跟踪')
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
.r10-guarantee-page {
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
