<template>
  <div class="aging-analysis-page">
    <ReportFilter
      ref="filterRef"
      :show-date-range="false"
      show-building
      :show-search="true"
      @search="handleSearch"
      @export="handleExport"
    />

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
        <vxe-column type="seq" :title="t('common.seq')" width="55" align="center" />
        <vxe-column field="contractNo" :title="t('report.agingAnalysis.contractNo')" min-width="140" align="center">
          <template #default="{ row }">
            <span class="contract-no">{{ row.contractNo }}</span>
          </template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.agingAnalysis.merchantName')" min-width="120" />
        <vxe-column field="totalOverdue" :title="t('report.agingAnalysis.totalOverdue')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount total">{{ formatMoney(row.totalOverdue) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="notOverdue" :title="t('report.agingAnalysis.notOverdue')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.notOverdue) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="within30" :title="t('report.agingAnalysis.within30')" width="120" align="right">
          <template #default="{ row }">
            <span :class="{ 'amount-danger': row.within30 > 0 }">{{ formatMoney(row.within30) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="within31to60" :title="t('report.agingAnalysis.within31to60')" width="120" align="right">
          <template #default="{ row }">
            <span :class="{ 'amount-danger': row.within31to60 > 0 }">{{ formatMoney(row.within31to60) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="within61to90" :title="t('report.agingAnalysis.within61to90')" width="120" align="right">
          <template #default="{ row }">
            <span :class="{ 'amount-danger': row.within61to90 > 0 }">{{ formatMoney(row.within61to90) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="over90" :title="t('report.agingAnalysis.over90')" width="120" align="right">
          <template #default="{ row }">
            <span :class="{ 'amount-danger-severe': row.over90 > 0 }">{{ formatMoney(row.over90) }}</span>
          </template>
        </vxe-column>
      </vxe-table>
    </div>

    <vxe-pager
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="allData.length"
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
import { getAgingAnalysis } from '@/api/report/index'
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

const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const footerMethod = ({ data }) => {
  if (!data || !data.length) return []
  const fields = ['totalOverdue', 'notOverdue', 'within30', 'within31to60', 'within61to90', 'over90']
  const sums = fields.map(f => {
    const val = allData.value.reduce((sum, row) => sum + (Number(row[f]) || 0), 0)
    return formatMoney(val)
  })
  return [['合计', '', sums[0], sums[1], sums[2], sums[3], sums[4], sums[5]]]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const requestParams = {}
    if (params.buildingId) requestParams.buildingId = params.buildingId

    const res = await getAgingAnalysis(requestParams)
    if (res.code === 200) {
      allData.value = res.data || []
      queryParams.value.page = 1
    }
  } catch (error) {
    console.error('Load aging analysis failed:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = (params) => {
  queryParams.value.page = 1
  loadData(params)
}

const handleExport = () => {
  if (!allData.value.length) {
    ElMessage.warning(t('common.noData') || '暂无数据可导出')
    return
  }
  const columns = [
    { key: 'contractNo', title: t('report.agingAnalysis.contractNo') },
    { key: 'merchantName', title: t('report.agingAnalysis.merchantName') },
    { key: 'totalOverdue', title: t('report.agingAnalysis.totalOverdue') },
    { key: 'notOverdue', title: t('report.agingAnalysis.notOverdue') },
    { key: 'within30', title: t('report.agingAnalysis.within30') },
    { key: 'within31to60', title: t('report.agingAnalysis.within31to60') },
    { key: 'within61to90', title: t('report.agingAnalysis.within61to90') },
    { key: 'over90', title: t('report.agingAnalysis.over90') }
  ]
  exportToExcel(allData.value, columns, t('report.agingAnalysis.title'))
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
.aging-analysis-page {
  padding: 16px;
  background: var(--bg-section);

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;

    .contract-no {
      font-family: monospace;
      font-size: 12px;
    }

    .amount {
      font-weight: 500;
    }

    .amount.total {
      font-weight: 700;
      color: var(--text-primary);
    }

    .amount-danger {
      color: var(--warning);
      font-weight: 600;
    }

    .amount-danger-severe {
      color: var(--danger);
      font-weight: 700;
    }
  }
}
</style>
