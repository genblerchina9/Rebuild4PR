<template>
  <div class="energy-allocation-page">
    <ReportFilter ref="filterRef" show-building @search="handleSearch" @export="handleExport">
      <template #extra>
        <el-form-item :label="t('report.energyAllocation.meterType')">
          <el-select v-model="meterType" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="电费" value="ELECTRICITY" />
            <el-option label="水费" value="WATER" />
            <el-option label="燃气" value="GAS" />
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
        <vxe-column field="yearMonth" :title="t('report.energyAllocation.yearMonth')" width="90" align="center" />
        <vxe-column field="meterTypeName" :title="t('report.energyAllocation.meterTypeName')" width="80" align="center" />
        <vxe-column field="meterCode" :title="t('report.energyAllocation.meterCode')" width="110" align="center">
          <template #default="{ row }"><span class="mono">{{ row.meterCode }}</span></template>
        </vxe-column>
        <vxe-column field="meterName" :title="t('report.energyAllocation.meterName')" min-width="120" />
        <vxe-column field="merchantName" :title="t('report.energyAllocation.merchantName')" min-width="110" />
        <vxe-column field="shopName" :title="t('report.energyAllocation.shopName')" min-width="100" />
        <vxe-column field="previousReading" :title="t('report.energyAllocation.previousReading')" width="90" align="right" />
        <vxe-column field="currentReading" :title="t('report.energyAllocation.currentReading')" width="90" align="right" />
        <vxe-column field="usageAmount" :title="t('report.energyAllocation.usageAmount')" width="80" align="right">
          <template #default="{ row }"><span class="usage">{{ row.usageAmount }}</span></template>
        </vxe-column>
        <vxe-column field="unit" :title="t('report.energyAllocation.unit')" width="50" align="center" />
        <vxe-column field="unitPrice" :title="t('report.energyAllocation.unitPrice')" width="80" align="right">
          <template #default="{ row }">{{ row.unitPrice != null ? Number(row.unitPrice).toFixed(2) : '-' }}</template>
        </vxe-column>
        <vxe-column field="feeAmount" :title="t('report.energyAllocation.feeAmount')" width="110" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.feeAmount) }}</span></template>
        </vxe-column>
        <vxe-column field="readingDate" :title="t('report.energyAllocation.readingDate')" width="110" align="center" />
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
import { getEnergyAllocation } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false), isFullscreen = ref(false), tableRef = ref(), toolbarRef = ref(), filterRef = ref(), tableHeight = ref(500)
const allData = ref([]), meterType = ref(null)
const queryParams = ref({ page: 1, size: 20 })
const pageData = computed(() => allData.value.slice((queryParams.value.page - 1) * queryParams.value.size, queryParams.value.page * queryParams.value.size))
const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const formatMoney = (a) => { if (a == null) return '-'; return Number(a).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) }

const footerMethod = () => {
  if (!allData.value.length) return []
  const total = formatMoney(allData.value.reduce((s, r) => s + (Number(r.feeAmount) || 0), 0))
  return [['合计', '', '', '', '', '', '', '', '', '', '', '', total, '']]
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.startMonth) req.startMonth = params.startMonth
    if (params.endMonth) req.endMonth = params.endMonth
    if (params.buildingId) req.buildingId = params.buildingId
    if (meterType.value) req.meterType = meterType.value
    const res = await getEnergyAllocation(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = (params) => { queryParams.value.page = 1; loadData(params) }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'yearMonth', title: t('report.energyAllocation.yearMonth') },
    { key: 'meterTypeName', title: t('report.energyAllocation.meterTypeName') },
    { key: 'meterCode', title: t('report.energyAllocation.meterCode') },
    { key: 'merchantName', title: t('report.energyAllocation.merchantName') },
    { key: 'shopName', title: t('report.energyAllocation.shopName') },
    { key: 'usageAmount', title: t('report.energyAllocation.usageAmount') },
    { key: 'unitPrice', title: t('report.energyAllocation.unitPrice') },
    { key: 'feeAmount', title: t('report.energyAllocation.feeAmount') }
  ]
  exportToExcel(allData.value, columns, t('report.energyAllocation.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }
onMounted(() => { nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) }); loadData() })
</script>

<style lang="scss" scoped>
.energy-allocation-page { padding: 16px; background: var(--bg-section);
  .table-container { background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px;
    .mono { font-family: monospace; font-size: 12px; }
    .usage { font-weight: 600; }
    .amount { font-weight: 500; }
  }
}
</style>
