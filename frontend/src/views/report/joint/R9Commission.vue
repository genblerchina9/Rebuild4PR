<template>
  <div class="r9-commission-page">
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
        <vxe-column field="commissionRate" title="佣金点数(%)" width="110" align="center">
          <template #default="{ row }">{{ row.commissionRate != null ? Number(row.commissionRate).toFixed(2) + '%' : '-' }}</template>
        </vxe-column>
        <vxe-column field="salesAmount" title="销售额" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.salesAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="commissionAmount" title="佣金金额" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.commissionAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="period" title="统计周期" width="100" align="center" />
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
import { getR9Commission } from '@/api/report/index'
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
  { label: '商户数', value: '-' },
  { label: '总销售额', value: '-' },
  { label: '总佣金金额', value: '-' },
  { label: '平均佣金率', value: '-' }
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

const footerMethod = () => {
  if (!allData.value.length) return []
  const totalSales = allData.value.reduce((s, r) => s + (Number(r.salesAmount) || 0), 0)
  const totalCommission = allData.value.reduce((s, r) => s + (Number(r.commissionAmount) || 0), 0)
  return [['合计', '', '', '', formatMoney(totalSales), formatMoney(totalCommission), '']]
}

const updateKpiCards = () => {
  if (!allData.value.length) {
    kpiCards.value = [
      { label: '商户数', value: '-' },
      { label: '总销售额', value: '-' },
      { label: '总佣金金额', value: '-' },
      { label: '平均佣金率', value: '-' }
    ]
    return
  }
  const merchantCount = new Set(allData.value.map(r => r.merchantName)).size
  const totalSales = allData.value.reduce((s, r) => s + (Number(r.salesAmount) || 0), 0)
  const totalCommission = allData.value.reduce((s, r) => s + (Number(r.commissionAmount) || 0), 0)
  const avgRate = allData.value.reduce((s, r) => s + (Number(r.commissionRate) || 0), 0) / allData.value.length
  kpiCards.value = [
    { label: '商户数', value: merchantCount },
    { label: '总销售额', value: formatMoney(totalSales) },
    { label: '总佣金金额', value: formatMoney(totalCommission) },
    { label: '平均佣金率', value: avgRate.toFixed(2) + '%' }
  ]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.startDate) req.startDate = params.startDate
    if (params.endDate) req.endDate = params.endDate
    if (params.buildingId) req.buildingId = params.buildingId
    const res = await getR9Commission(req)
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
    { key: 'commissionRate', title: '佣金点数(%)' },
    { key: 'salesAmount', title: '销售额' },
    { key: 'commissionAmount', title: '佣金金额' },
    { key: 'period', title: '统计周期' }
  ]
  exportToExcel(allData.value, columns, '佣金点数分析')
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
.r9-commission-page {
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
