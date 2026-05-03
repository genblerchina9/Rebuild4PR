<template>
  <div class="receivable-detail-page">
    <ReportFilter
      ref="filterRef"
      show-building
      @search="handleSearch"
      @export="handleExport"
    >
      <template #extra>
        <el-form-item :label="t('report.receivableDetail.feeStatusFilter')">
          <el-select v-model="feeStatus" :placeholder="t('common.selectPlaceholder')" clearable style="width: 140px" :teleported="false">
            <el-option :label="t('report.receivableDetail.statusPaid')" value="PAID" />
            <el-option :label="t('report.receivableDetail.statusPending')" value="PENDING" />
            <el-option :label="t('report.receivableDetail.statusOverdue')" value="OVERDUE" />
          </el-select>
        </el-form-item>
      </template>
    </ReportFilter>

    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #tools>
        <el-button circle :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleFullscreen">
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>

    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="pageData"
        :export-config="exportConfig"
        :print-config="{}"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
        show-footer
        :footer-method="footerMethod"
      >
        <!-- Fixed left columns -->
        <vxe-column type="seq" :title="t('common.seq')" width="50" align="center" fixed="left" />
        <vxe-column field="yearMonth" :title="t('report.receivableDetail.yearMonth')" width="85" align="center" fixed="left" />
        <vxe-column field="contractNo" :title="t('report.receivableDetail.contractNo')" min-width="130" align="center" fixed="left">
          <template #default="{ row }">
            <span class="contract-no">{{ row.contractNo }}</span>
          </template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.receivableDetail.merchantName')" min-width="110" fixed="left" />
        <vxe-column field="brandName" :title="t('report.receivableDetail.brandName')" min-width="80" />
        <vxe-column field="assetName" :title="t('report.receivableDetail.assetName')" min-width="90" />

        <!-- Dynamic flat columns: feeItem-费用 / feeItem-应收 / feeItem-实收 -->
        <vxe-column
          v-for="col in dynamicColumns"
          :key="col.field"
          :field="col.field"
          :title="col.title"
          :header-class-name="col.headerClass"
          width="85"
          align="right"
        >
          <template #default="{ row }">
            <span v-if="row[col.field]" :class="col.cellClass">{{ formatMoney(row[col.field]) }}</span>
            <span v-else class="empty-cell">-</span>
          </template>
        </vxe-column>

        <!-- Right summary columns -->
        <vxe-column field="totalFee" :title="t('report.receivableDetail.totalReceivable')" width="110" align="right" fixed="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.totalFee) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="totalReceived" :title="t('report.receivableDetail.totalPaid')" width="110" align="right" fixed="right">
          <template #default="{ row }">
            <span class="amount received">{{ formatMoney(row.totalReceived) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="totalDiff" :title="t('report.receivableDetail.totalDiff')" width="110" align="right" fixed="right">
          <template #default="{ row }">
            <span :class="{ 'amount-danger': row.totalDiff > 0 }">{{ formatMoney(row.totalDiff) }}</span>
          </template>
        </vxe-column>
      </vxe-table>
    </div>

    <vxe-pager
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="pivotedData.length"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import ReportFilter from '@/components/ReportFilter/index.vue'
import { getReceivableDetail } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()

const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const rawFlatData = ref([])
const feeStatus = ref(null)

const queryParams = ref({ page: 1, size: 20 })

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }

const formatMoney = (amount) => {
  if (amount === null || amount === undefined || amount === 0) return '-'
  return Number(amount).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// Extract unique fee items, assign short numeric keys to avoid Chinese characters in field names
const feeItemIndex = computed(() => {
  const items = new Set()
  rawFlatData.value.forEach(row => {
    if (row.feeItemName) items.add(row.feeItemName)
  })
  const arr = Array.from(items).sort()
  const map = new Map()
  arr.forEach((name, i) => map.set(name, i))
  return { names: arr, map }
})

// Generate flat dynamic columns with safe field names: f0_a (费用), f0_r (应收), f0_p (实收)
const dynamicColumns = computed(() => {
  const cols = []
  feeItemIndex.value.names.forEach((name, idx) => {
    cols.push({ field: `f${idx}_a`, title: name + '(费用)', headerClass: 'fee-col-amount', cellClass: 'amount' })
    cols.push({ field: `f${idx}_r`, title: name + '(应收)', headerClass: 'fee-col-receivable', cellClass: 'amount' })
    cols.push({ field: `f${idx}_p`, title: name + '(实收)', headerClass: 'fee-col-received', cellClass: 'amount received' })
  })
  return cols
})

// Pivot: group by yearMonth + contractNo + merchantName
const pivotedData = computed(() => {
  const flat = rawFlatData.value
  if (!flat.length) return []

  const feeMap = feeItemIndex.value.map
  const groupMap = new Map()

  flat.forEach(row => {
    const key = [row.yearMonth || '', row.contractNo || '', row.merchantName || '', row.brandName || '', row.assetName || ''].join('||')
    if (!groupMap.has(key)) {
      groupMap.set(key, {
        yearMonth: row.yearMonth,
        contractNo: row.contractNo,
        merchantName: row.merchantName,
        brandName: row.brandName,
        assetName: row.assetName,
        totalFee: 0,
        totalReceived: 0,
        totalDiff: 0
      })
    }
    const group = groupMap.get(key)
    const feeIdx = feeMap.get(row.feeItemName)
    if (feeIdx !== undefined) {
      const feeAmount = Number(row.receivableAmount) || 0
      const received = Number(row.paidAmount) || 0
      const outstanding = feeAmount - received

      group[`f${feeIdx}_a`] = (group[`f${feeIdx}_a`] || 0) + feeAmount
      group[`f${feeIdx}_r`] = (group[`f${feeIdx}_r`] || 0) + outstanding
      group[`f${feeIdx}_p`] = (group[`f${feeIdx}_p`] || 0) + received

      group.totalFee += feeAmount
      group.totalReceived += received
      group.totalDiff += outstanding
    }
  })

  return Array.from(groupMap.values())
})

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return pivotedData.value.slice(start, start + queryParams.value.size)
})

// Footer
const footerMethod = () => {
  const data = pivotedData.value
  if (!data.length) return []

  const footerRow = ['', '', '', '', '']

  dynamicColumns.value.forEach(col => {
    const sum = data.reduce((acc, row) => acc + (Number(row[col.field]) || 0), 0)
    footerRow.push(formatMoney(sum))
  })

  const totalFee = data.reduce((acc, row) => acc + (Number(row.totalFee) || 0), 0)
  const totalReceived = data.reduce((acc, row) => acc + (Number(row.totalReceived) || 0), 0)
  const totalDiff = data.reduce((acc, row) => acc + (Number(row.totalDiff) || 0), 0)
  footerRow.push(formatMoney(totalFee))
  footerRow.push(formatMoney(totalReceived))
  footerRow.push(formatMoney(totalDiff))

  return [footerRow]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const requestParams = {}
    if (params.startMonth) requestParams.startMonth = params.startMonth
    if (params.endMonth) requestParams.endMonth = params.endMonth
    if (params.buildingId) requestParams.buildingId = params.buildingId
    if (feeStatus.value) requestParams.feeStatus = feeStatus.value

    const res = await getReceivableDetail(requestParams)
    if (res.code === 200) {
      rawFlatData.value = res.data || []
      queryParams.value.page = 1
    }
  } catch (error) {
    console.error('Load receivable detail failed:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = (params) => {
  queryParams.value.page = 1
  loadData(params)
}

const handleExport = () => {
  const data = pivotedData.value
  if (!data.length) {
    ElMessage.warning(t('common.noData') || '暂无数据可导出')
    return
  }

  const columns = [
    { key: 'yearMonth', title: t('report.receivableDetail.yearMonth') },
    { key: 'contractNo', title: t('report.receivableDetail.contractNo') },
    { key: 'merchantName', title: t('report.receivableDetail.merchantName') },
    { key: 'brandName', title: t('report.receivableDetail.brandName') },
    { key: 'assetName', title: t('report.receivableDetail.assetName') }
  ]

  dynamicColumns.value.forEach(col => {
    columns.push({ key: col.field, title: col.title })
  })

  columns.push(
    { key: 'totalFee', title: t('report.receivableDetail.totalReceivable') },
    { key: 'totalReceived', title: t('report.receivableDetail.totalPaid') },
    { key: 'totalDiff', title: t('report.receivableDetail.totalDiff') }
  )

  exportToExcel(data, columns, '应收实收明细')
}

const handlePageChange = () => {}

const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500
}

onMounted(() => {
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
  loadData()
})
</script>

<style lang="scss" scoped>
.receivable-detail-page {
  padding: 16px;
  background: var(--bg-section);

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .contract-no { font-family: monospace; font-size: 12px; }
    .amount { font-weight: 500; }
    .amount.received { color: var(--success, #67C23A); }
    .amount-danger { color: var(--danger); font-weight: 600; }
    .empty-cell { color: var(--text-placeholder, #c0c4cc); }
  }
}
</style>
