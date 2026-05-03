<template>
  <div class="renewal-warning-page">
    <ReportFilter ref="filterRef" :show-date-range="false" show-building @search="handleSearch" @export="handleExport">
      <template #extra>
        <el-form-item :label="t('report.renewalWarning.warningLevel')">
          <el-select v-model="warningLevel" :placeholder="t('common.selectPlaceholder')" clearable style="width: 160px" :teleported="false">
            <el-option :label="t('report.renewalWarning.levelUrgent')" value="URGENT" />
            <el-option :label="t('report.renewalWarning.levelWarning')" value="WARNING" />
            <el-option :label="t('report.renewalWarning.levelCaution')" value="CAUTION" />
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
      <vxe-table ref="tableRef" :data="pageData" :export-config="exportConfig" :print-config="{}" border stripe show-overflow="tooltip" :height="tableHeight">
        <vxe-column type="seq" :title="t('common.seq')" width="55" align="center" />
        <vxe-column field="contractNo" :title="t('report.renewalWarning.contractNo')" min-width="140" align="center">
          <template #default="{ row }"><span class="contract-no">{{ row.contractNo }}</span></template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.renewalWarning.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.renewalWarning.brandName')" min-width="90" />
        <vxe-column field="assetName" :title="t('report.renewalWarning.assetName')" min-width="100" />
        <vxe-column field="assetTypeName" :title="t('report.renewalWarning.assetTypeName')" width="90" align="center" />
        <vxe-column field="leaseArea" :title="t('report.renewalWarning.leaseArea')" width="100" align="right">
          <template #default="{ row }">{{ row.leaseArea != null ? Number(row.leaseArea).toFixed(2) : '-' }}</template>
        </vxe-column>
        <vxe-column field="monthlyRent" :title="t('report.renewalWarning.monthlyRent')" width="110" align="right">
          <template #default="{ row }"><span class="amount">{{ formatMoney(row.monthlyRent) }}</span></template>
        </vxe-column>
        <vxe-column field="contractStart" :title="t('report.renewalWarning.contractStart')" width="110" align="center" />
        <vxe-column field="contractEnd" :title="t('report.renewalWarning.contractEnd')" width="110" align="center" />
        <vxe-column field="remainingDays" :title="t('report.renewalWarning.remainingDays')" width="100" align="center">
          <template #default="{ row }">
            <span class="remaining-badge" :class="'level-' + (row.warningLevel || '').toLowerCase()">
              {{ row.remainingDays }}天
            </span>
          </template>
        </vxe-column>
        <vxe-column field="warningLevel" :title="t('report.renewalWarning.warningLevel')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getLevelType(row.warningLevel)" size="small">
              {{ getLevelLabel(row.warningLevel) }}
            </el-tag>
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
import { getRenewalWarning } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const allData = ref([])
const warningLevel = ref(null)
const queryParams = ref({ page: 1, size: 20 })

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return allData.value.slice(start, start + queryParams.value.size)
})

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const formatMoney = (a) => { if (a == null) return '-'; return Number(a).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) }
const getLevelType = (l) => { return { URGENT: 'danger', WARNING: 'warning', CAUTION: 'info', NORMAL: 'success' }[l] || 'info' }
const getLevelLabel = (l) => {
  const map = { URGENT: 'report.renewalWarning.levelUrgent', WARNING: 'report.renewalWarning.levelWarning', CAUTION: 'report.renewalWarning.levelCaution', NORMAL: 'report.renewalWarning.levelNormal' }
  return map[l] ? t(map[l]) : '-'
}

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.buildingId) req.buildingId = params.buildingId
    if (warningLevel.value) req.warningLevel = warningLevel.value
    const res = await getRenewalWarning(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = (params) => { queryParams.value.page = 1; loadData(params) }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'contractNo', title: t('report.renewalWarning.contractNo') },
    { key: 'merchantName', title: t('report.renewalWarning.merchantName') },
    { key: 'brandName', title: t('report.renewalWarning.brandName') },
    { key: 'assetName', title: t('report.renewalWarning.assetName') },
    { key: 'contractEnd', title: t('report.renewalWarning.contractEnd') },
    { key: 'remainingDays', title: t('report.renewalWarning.remainingDays') }
  ]
  exportToExcel(allData.value, columns, t('report.renewalWarning.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }

onMounted(() => {
  nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) })
  loadData()
})
</script>

<style lang="scss" scoped>
.renewal-warning-page {
  padding: 16px;
  background: var(--bg-section);
  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-base);
    border-radius: 8px;
    margin-bottom: 16px;
    .contract-no { font-family: monospace; font-size: 12px; }
    .amount { font-weight: 500; }
    .remaining-badge {
      display: inline-block; padding: 2px 8px; border-radius: 4px; font-weight: 600; font-size: 12px;
      &.level-urgent { background: var(--bg-danger-light); color: var(--danger); }
      &.level-warning { background: var(--bg-warning-light); color: var(--warning); }
      &.level-caution { background: var(--bg-info-light); color: var(--primary); }
      &.level-normal { background: var(--bg-success-light); color: var(--success); }
    }
  }
}
</style>
