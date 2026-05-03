<template>
  <div class="deposit-ledger-page">
    <ReportFilter ref="filterRef" :show-date-range="false" @search="handleSearch" @export="handleExport">
      <template #extra>
        <el-form-item :label="t('report.depositLedger.keyword')">
          <el-input v-model="keyword" placeholder="合同号/商户" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item :label="t('report.depositLedger.depositType')">
          <el-select v-model="depositType" placeholder="全部" clearable style="width: 130px" :teleported="false">
            <el-option label="意向金" value="INTENTION" />
            <el-option label="合同保证金" value="CONTRACT" />
            <el-option label="装修保证金" value="RENOVATION" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.depositLedger.status')">
          <el-select v-model="statusFilter" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="已收" value="RECEIVED" />
            <el-option label="部分退还" value="PARTIAL_REFUND" />
            <el-option label="已退还" value="REFUNDED" />
            <el-option label="已扣抵" value="DEDUCTED" />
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
        <vxe-column field="depositNo" :title="t('report.depositLedger.depositNo')" width="140" align="center">
          <template #default="{ row }"><span class="mono">{{ row.depositNo }}</span></template>
        </vxe-column>
        <vxe-column field="contractNo" :title="t('report.depositLedger.contractNo')" min-width="140" align="center">
          <template #default="{ row }"><span class="mono">{{ row.contractNo }}</span></template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.depositLedger.merchantName')" min-width="120" />
        <vxe-column field="depositTypeName" :title="t('report.depositLedger.depositTypeName')" width="110" align="center" />
        <vxe-column field="totalAmount" :title="t('report.depositLedger.totalAmount')" width="110" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.totalAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="deductedAmount" :title="t('report.depositLedger.deductedAmount')" width="100" align="right">
          <template #default="{ row }">{{ formatMoney(row.deductedAmount) }}</template>
        </vxe-column>
        <vxe-column field="refundedAmount" :title="t('report.depositLedger.refundedAmount')" width="100" align="right">
          <template #default="{ row }">{{ formatMoney(row.refundedAmount) }}</template>
        </vxe-column>
        <vxe-column field="balance" :title="t('report.depositLedger.balance')" width="110" align="right">
          <template #default="{ row }"><span class="amount" :class="{ 'amount-warn': row.balance > 0 }">{{ formatMoney(row.balance) }}</span></template>
        </vxe-column>
        <vxe-column field="statusName" :title="t('report.depositLedger.statusName')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="{ '已收': 'success', '部分退还': 'warning', '已退还': 'info', '已扣抵': 'info' }[row.statusName] || 'info'" size="small">{{ row.statusName }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="receiveDate" :title="t('report.depositLedger.receiveDate')" width="110" align="center" />
        <vxe-column field="receiveMethodName" :title="t('report.depositLedger.receiveMethodName')" width="100" align="center" />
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
import { getDepositLedger } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false), isFullscreen = ref(false), tableRef = ref(), toolbarRef = ref(), filterRef = ref(), tableHeight = ref(500)
const allData = ref([]), keyword = ref(null), depositType = ref(null), statusFilter = ref(null)
const queryParams = ref({ page: 1, size: 20 })
const pageData = computed(() => allData.value.slice((queryParams.value.page - 1) * queryParams.value.size, queryParams.value.page * queryParams.value.size))
const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const formatMoney = (a) => { if (a == null) return '-'; return Number(a).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) }

const footerMethod = () => {
  if (!allData.value.length) return []
  const fields = ['totalAmount', 'deductedAmount', 'refundedAmount', 'balance']
  const sums = fields.map(f => formatMoney(allData.value.reduce((s, r) => s + (Number(r[f]) || 0), 0)))
  return [['合计', '', '', '', '', sums[0], sums[1], sums[2], sums[3], '', '']]
}

const loadData = async () => {
  loading.value = true
  try {
    const req = {}
    if (keyword.value) req.keyword = keyword.value
    if (depositType.value) req.depositType = depositType.value
    if (statusFilter.value) req.status = statusFilter.value
    const res = await getDepositLedger(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = () => { queryParams.value.page = 1; loadData() }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'depositNo', title: t('report.depositLedger.depositNo') },
    { key: 'contractNo', title: t('report.depositLedger.contractNo') },
    { key: 'merchantName', title: t('report.depositLedger.merchantName') },
    { key: 'depositTypeName', title: t('report.depositLedger.depositTypeName') },
    { key: 'totalAmount', title: t('report.depositLedger.totalAmount') },
    { key: 'deductedAmount', title: t('report.depositLedger.deductedAmount') },
    { key: 'refundedAmount', title: t('report.depositLedger.refundedAmount') },
    { key: 'balance', title: t('report.depositLedger.balance') },
    { key: 'statusName', title: t('report.depositLedger.statusName') },
    { key: 'receiveDate', title: t('report.depositLedger.receiveDate') }
  ]
  exportToExcel(allData.value, columns, t('report.depositLedger.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }
onMounted(() => { nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) }); loadData() })
</script>

<style lang="scss" scoped>
.deposit-ledger-page { padding: 16px; background: var(--bg-section);
  .table-container { background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px;
    .mono { font-family: monospace; font-size: 12px; }
    .amount { font-weight: 500; }
    .amount-warn { color: var(--warning); font-weight: 600; }
  }
}
</style>
