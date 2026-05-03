<template>
  <div class="overdue-detail-page">
    <ReportFilter ref="filterRef" :show-date-range="false" show-building @search="handleSearch" @export="handleExport">
      <template #extra>
        <el-form-item :label="t('report.overdueDetail.overdueRangeFilter')">
          <el-select v-model="overdueRange" placeholder="全部" clearable style="width: 130px" :teleported="false">
            <el-option label="1-30天" value="1-30" />
            <el-option label="31-60天" value="31-60" />
            <el-option label="61-90天" value="61-90" />
            <el-option label="90天以上" value="90+" />
          </el-select>
        </el-form-item>
      </template>
    </ReportFilter>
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
        <vxe-column field="contractNo" :title="t('report.overdueDetail.contractNo')" min-width="140" align="center">
          <template #default="{ row }"><span class="mono">{{ row.contractNo }}</span></template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.overdueDetail.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.overdueDetail.brandName')" min-width="90" />
        <vxe-column field="assetName" :title="t('report.overdueDetail.assetName')" min-width="100" />
        <vxe-column field="yearMonth" :title="t('report.overdueDetail.yearMonth')" width="90" align="center" />
        <vxe-column field="planAmount" :title="t('report.overdueDetail.planAmount')" width="110" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.planAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="paidAmount" :title="t('report.overdueDetail.paidAmount')" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.paidAmount) }}</template>
        </vxe-column>
        <vxe-column field="overdueAmount" :title="t('report.overdueDetail.overdueAmount')" width="110" align="right">
          <template #default="{ row }"><span class="amount-danger">{{ formatMoney(row.overdueAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="overdueDays" :title="t('report.overdueDetail.overdueDays')" width="90" align="center">
          <template #default="{ row }"><span class="days-badge" :class="getDaysClass(row.overdueDays)">{{ row.overdueDays }}天</span></template>
        </vxe-column>
        <vxe-column field="overdueRange" :title="t('report.overdueDetail.overdueRange')" width="90" align="center" />
        <vxe-column field="dueDate" :title="t('report.overdueDetail.dueDate')" width="110" align="center" />
        <vxe-column field="planStatusName" :title="t('report.overdueDetail.planStatusName')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.planStatus === 'OVERDUE' ? 'danger' : 'warning'" size="small">{{ row.planStatusName }}</el-tag>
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
import { getOverdueDetail } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false), isFullscreen = ref(false), tableRef = ref(), toolbarRef = ref(), filterRef = ref(), tableHeight = ref(500)
const allData = ref([]), overdueRange = ref(null)
const queryParams = ref({ page: 1, size: 20 })
const pageData = computed(() => allData.value.slice((queryParams.value.page - 1) * queryParams.value.size, queryParams.value.page * queryParams.value.size))
const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const formatMoney = (a) => { if (a == null) return '-'; return Number(a).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) }
const getDaysClass = (d) => { if (d > 90) return 'days-severe'; if (d > 60) return 'days-danger'; if (d > 30) return 'days-warn'; return 'days-normal' }

const footerMethod = () => {
  if (!allData.value.length) return []
  const fields = ['planAmount', 'paidAmount', 'overdueAmount']
  const sums = fields.map(f => formatMoney(allData.value.reduce((s, r) => s + (Number(r[f]) || 0), 0)))
  return [['合计', '', '', '', '', '', sums[0], sums[1], sums[2], '', '', '', '']]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.buildingId) req.buildingId = params.buildingId
    if (overdueRange.value) req.overdueRange = overdueRange.value
    const res = await getOverdueDetail(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = (params) => { queryParams.value.page = 1; loadData(params) }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'contractNo', title: t('report.overdueDetail.contractNo') },
    { key: 'merchantName', title: t('report.overdueDetail.merchantName') },
    { key: 'brandName', title: t('report.overdueDetail.brandName') },
    { key: 'assetName', title: t('report.overdueDetail.assetName') },
    { key: 'yearMonth', title: t('report.overdueDetail.yearMonth') },
    { key: 'planAmount', title: t('report.overdueDetail.planAmount') },
    { key: 'paidAmount', title: t('report.overdueDetail.paidAmount') },
    { key: 'overdueAmount', title: t('report.overdueDetail.overdueAmount') },
    { key: 'overdueDays', title: t('report.overdueDetail.overdueDays') },
    { key: 'overdueRange', title: t('report.overdueDetail.overdueRange') },
    { key: 'dueDate', title: t('report.overdueDetail.dueDate') }
  ]
  exportToExcel(allData.value, columns, t('report.overdueDetail.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }
onMounted(() => { nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) }); loadData() })
</script>

<style lang="scss" scoped>
.overdue-detail-page { padding: 16px; background: var(--bg-section);
  .table-container { background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px;
    .mono { font-family: monospace; font-size: 12px; }
    .amount { font-weight: 500; }
    .amount-danger { color: var(--danger); font-weight: 600; }
    .days-badge { display: inline-block; padding: 2px 8px; border-radius: 4px; font-weight: 600; font-size: 12px; }
    .days-normal { background: var(--bg-warning-light); color: var(--warning); }
    .days-warn { background: var(--bg-warning-light); color: var(--warning); }
    .days-danger { background: var(--bg-danger-light); color: var(--danger); }
    .days-severe { background: var(--danger); color: #fff; }
  }
}
</style>
