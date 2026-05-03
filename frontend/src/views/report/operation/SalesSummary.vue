<template>
  <div class="sales-summary-page">
    <ReportFilter ref="filterRef" @search="handleSearch" @export="handleExport" />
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
        <vxe-column field="yearMonth" :title="t('report.salesSummary.yearMonth')" width="90" align="center" />
        <vxe-column field="merchantName" :title="t('report.salesSummary.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.salesSummary.brandName')" min-width="90" />
        <vxe-column field="shopName" :title="t('report.salesSummary.shopName')" min-width="100" />
        <vxe-column field="salesAmount" :title="t('report.salesSummary.salesAmount')" width="130" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.salesAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="totalQuantity" :title="t('report.salesSummary.totalQuantity')" width="80" align="center" />
        <vxe-column field="efficiency" :title="t('report.salesSummary.efficiency')" width="100" align="right">
          <template #default="{ row }">{{ row.efficiency != null ? Number(row.efficiency).toFixed(2) : '-' }}</template>
        </vxe-column>
        <vxe-column field="prevYearSales" :title="t('report.salesSummary.prevYearSales')" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.prevYearSales) }}</template>
        </vxe-column>
        <vxe-column field="yoyRate" :title="t('report.salesSummary.yoyRate')" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.yoyRate != null" :class="{ 'yoy-up': row.yoyRate > 0, 'yoy-down': row.yoyRate < 0 }">
              {{ row.yoyRate > 0 ? '+' : '' }}{{ row.yoyRate }}%
            </span>
            <span v-else>-</span>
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
import { getSalesSummary } from '@/api/report/index'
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

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return allData.value.slice(start, start + queryParams.value.size)
})

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const formatMoney = (a) => { if (a == null) return '-'; return Number(a).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) }

const footerMethod = () => {
  if (!allData.value.length) return []
  const total = allData.value.reduce((sum, r) => sum + (Number(r.salesAmount) || 0), 0)
  return [['合计', '', '', '', '', formatMoney(total), '', '', '', '']]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.startMonth) req.startMonth = params.startMonth
    if (params.endMonth) req.endMonth = params.endMonth
    const res = await getSalesSummary(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = (params) => { queryParams.value.page = 1; loadData(params) }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'yearMonth', title: t('report.salesSummary.yearMonth') },
    { key: 'merchantName', title: t('report.salesSummary.merchantName') },
    { key: 'brandName', title: t('report.salesSummary.brandName') },
    { key: 'shopName', title: t('report.salesSummary.shopName') },
    { key: 'salesAmount', title: t('report.salesSummary.salesAmount') },
    { key: 'efficiency', title: t('report.salesSummary.efficiency') },
    { key: 'prevYearSales', title: t('report.salesSummary.prevYearSales') },
    { key: 'yoyRate', title: t('report.salesSummary.yoyRate') }
  ]
  exportToExcel(allData.value, columns, t('report.salesSummary.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }

onMounted(() => {
  nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) })
  loadData()
})
</script>

<style lang="scss" scoped>
.sales-summary-page {
  padding: 16px;
  background: var(--bg-section);
  .table-container {
    background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px;
    .amount { font-weight: 500; }
    .yoy-up { color: var(--success); font-weight: 600; }
    .yoy-down { color: var(--danger); font-weight: 600; }
  }
}
</style>
