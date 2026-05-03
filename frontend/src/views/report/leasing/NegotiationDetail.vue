<template>
  <div class="negotiation-detail-page">
    <ReportFilter ref="filterRef" :show-date-range="false" @search="handleSearch" @export="handleExport">
      <template #extra>
        <el-form-item :label="t('report.negotiationDetail.statusFilter')">
          <el-select v-model="statusFilter" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="跟进中" value="FOLLOWING" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.negotiationDetail.resultFilter')">
          <el-select v-model="resultFilter" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="积极" value="POSITIVE" />
            <el-option label="一般" value="NEUTRAL" />
            <el-option label="消极" value="NEGATIVE" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.negotiationDetail.keyword')">
          <el-input v-model="keyword" placeholder="商户/品牌" clearable style="width: 160px" />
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
        <vxe-column field="negotiationDate" :title="t('report.negotiationDetail.negotiationDate')" width="110" align="center" />
        <vxe-column field="merchantName" :title="t('report.negotiationDetail.merchantName')" min-width="120" />
        <vxe-column field="brandName" :title="t('report.negotiationDetail.brandName')" min-width="90" />
        <vxe-column field="assetName" :title="t('report.negotiationDetail.assetName')" min-width="100" />
        <vxe-column field="negotiationTypeName" :title="t('report.negotiationDetail.negotiationTypeName')" width="90" align="center" />
        <vxe-column field="negotiator" :title="t('report.negotiationDetail.negotiator')" width="80" />
        <vxe-column field="resultName" :title="t('report.negotiationDetail.resultName')" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="{ 积极: 'success', 一般: 'warning', 消极: 'danger' }[row.resultName] || 'info'" size="small">{{ row.resultName || '-' }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="probabilityName" :title="t('report.negotiationDetail.probabilityName')" width="80" align="center">
          <template #default="{ row }">{{ row.probabilityName || '-' }}</template>
        </vxe-column>
        <vxe-column field="statusName" :title="t('report.negotiationDetail.statusName')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="{ '跟进中': 'warning', '已完成': 'success', '已取消': 'info' }[row.statusName] || 'info'" size="small">{{ row.statusName || '-' }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="followUpDate" :title="t('report.negotiationDetail.followUpDate')" width="110" align="center" />
        <vxe-column field="content" :title="t('report.negotiationDetail.content')" min-width="150">
          <template #default="{ row }">{{ row.content || '-' }}</template>
        </vxe-column>
        <vxe-column field="nextSteps" :title="t('report.negotiationDetail.nextSteps')" min-width="120">
          <template #default="{ row }">{{ row.nextSteps || '-' }}</template>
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
import { getNegotiationDetail } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const allData = ref([])
const statusFilter = ref(null)
const resultFilter = ref(null)
const keyword = ref(null)
const queryParams = ref({ page: 1, size: 20 })

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return allData.value.slice(start, start + queryParams.value.size)
})

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (statusFilter.value) req.status = statusFilter.value
    if (resultFilter.value) req.result = resultFilter.value
    if (keyword.value) req.keyword = keyword.value
    const res = await getNegotiationDetail(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = (params) => { queryParams.value.page = 1; loadData(params) }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'negotiationDate', title: t('report.negotiationDetail.negotiationDate') },
    { key: 'merchantName', title: t('report.negotiationDetail.merchantName') },
    { key: 'brandName', title: t('report.negotiationDetail.brandName') },
    { key: 'assetName', title: t('report.negotiationDetail.assetName') },
    { key: 'negotiator', title: t('report.negotiationDetail.negotiator') },
    { key: 'resultName', title: t('report.negotiationDetail.resultName') },
    { key: 'statusName', title: t('report.negotiationDetail.statusName') },
    { key: 'followUpDate', title: t('report.negotiationDetail.followUpDate') },
    { key: 'content', title: t('report.negotiationDetail.content') }
  ]
  exportToExcel(allData.value, columns, t('report.negotiationDetail.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }

onMounted(() => {
  nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) })
  loadData()
})
</script>

<style lang="scss" scoped>
.negotiation-detail-page {
  padding: 16px;
  background: var(--bg-section);
  .table-container { background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px; }
}
</style>
