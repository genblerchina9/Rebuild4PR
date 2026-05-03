<template>
  <div class="intention-conversion-page">
    <ReportFilter ref="filterRef" :show-date-range="false" @search="handleSearch" @export="handleExport">
      <template #extra>
        <el-form-item :label="t('report.intentionConversion.intentionStatus')">
          <el-select v-model="intentionStatus" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="有效" value="ACTIVE" />
            <el-option label="已转合同" value="CONVERTED" />
            <el-option label="已取消" value="CANCELLED" />
            <el-option label="已过期" value="EXPIRED" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.intentionConversion.keyword')">
          <el-input v-model="keyword" placeholder="编号/商户/品牌" clearable style="width: 160px" />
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
        <vxe-column field="intentionNo" :title="t('report.intentionConversion.intentionNo')" width="140" align="center">
          <template #default="{ row }"><span class="mono">{{ row.intentionNo }}</span></template>
        </vxe-column>
        <vxe-column field="merchantName" :title="t('report.intentionConversion.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.intentionConversion.brandName')" min-width="90" />
        <vxe-column field="assetName" :title="t('report.intentionConversion.assetName')" min-width="100" />
        <vxe-column field="assetTypeName" :title="t('report.intentionConversion.assetTypeName')" width="80" align="center" />
        <vxe-column field="intentionDate" :title="t('report.intentionConversion.intentionDate')" width="110" align="center" />
        <vxe-column field="proposedRent" :title="t('report.intentionConversion.proposedRent')" width="110" align="right">
          <template #default="{ row }">{{ row.proposedRent != null ? Number(row.proposedRent).toFixed(2) : '-' }}</template>
        </vxe-column>
        <vxe-column field="depositAmount" :title="t('report.intentionConversion.depositAmount')" width="100" align="right">
          <template #default="{ row }">{{ row.depositAmount != null ? Number(row.depositAmount).toFixed(2) : '-' }}</template>
        </vxe-column>
        <vxe-column field="intentionStatusName" :title="t('report.intentionConversion.intentionStatusName')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="{ '有效': 'success', '已转合同': 'primary', '已取消': 'info', '已过期': 'warning', '待确认': 'warning' }[row.intentionStatusName] || 'info'" size="small">{{ row.intentionStatusName }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="conversionStatus" :title="t('report.intentionConversion.conversionStatus')" width="90" align="center">
          <template #default="{ row }">
            <span :class="{ 'text-success': row.conversionStatus === '已签约', 'text-danger': row.conversionStatus === '已流失', 'text-muted': row.conversionStatus === '跟进中' }">{{ row.conversionStatus }}</span>
          </template>
        </vxe-column>
        <vxe-column field="contractNo" :title="t('report.intentionConversion.contractNo')" min-width="140">
          <template #default="{ row }">{{ row.contractNo || '-' }}</template>
        </vxe-column>
        <vxe-column field="expiryDate" :title="t('report.intentionConversion.expiryDate')" width="110" align="center" />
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
import { getIntentionConversion } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false), isFullscreen = ref(false), tableRef = ref(), toolbarRef = ref(), filterRef = ref(), tableHeight = ref(500)
const allData = ref([]), intentionStatus = ref(null), keyword = ref(null)
const queryParams = ref({ page: 1, size: 20 })
const pageData = computed(() => allData.value.slice((queryParams.value.page - 1) * queryParams.value.size, queryParams.value.page * queryParams.value.size))
const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }

const loadData = async () => {
  loading.value = true
  try {
    const req = {}
    if (intentionStatus.value) req.intentionStatus = intentionStatus.value
    if (keyword.value) req.keyword = keyword.value
    const res = await getIntentionConversion(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = () => { queryParams.value.page = 1; loadData() }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'intentionNo', title: t('report.intentionConversion.intentionNo') },
    { key: 'merchantName', title: t('report.intentionConversion.merchantName') },
    { key: 'brandName', title: t('report.intentionConversion.brandName') },
    { key: 'assetName', title: t('report.intentionConversion.assetName') },
    { key: 'intentionDate', title: t('report.intentionConversion.intentionDate') },
    { key: 'proposedRent', title: t('report.intentionConversion.proposedRent') },
    { key: 'intentionStatusName', title: t('report.intentionConversion.intentionStatusName') },
    { key: 'conversionStatus', title: t('report.intentionConversion.conversionStatus') },
    { key: 'contractNo', title: t('report.intentionConversion.contractNo') }
  ]
  exportToExcel(allData.value, columns, t('report.intentionConversion.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }
onMounted(() => { nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) }); loadData() })
</script>

<style lang="scss" scoped>
.intention-conversion-page { padding: 16px; background: var(--bg-section);
  .table-container { background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px;
    .mono { font-family: monospace; font-size: 12px; }
    .text-success { color: var(--success); font-weight: 600; }
    .text-danger { color: var(--danger); font-weight: 600; }
    .text-muted { color: var(--text-secondary); }
  }
}
</style>
