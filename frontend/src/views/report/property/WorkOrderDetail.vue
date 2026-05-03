<template>
  <div class="work-order-detail-page">
    <ReportFilter ref="filterRef" :date-type="'daterange'" show-building @search="handleSearch" @export="handleExport">
      <template #extra>
        <el-form-item :label="t('report.workOrderDetail.orderType')">
          <el-select v-model="orderType" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="报修" value="REPAIR" />
            <el-option label="巡检" value="INSPECTION" />
            <el-option label="保养" value="MAINTENANCE" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('report.workOrderDetail.status')">
          <el-select v-model="statusFilter" placeholder="全部" clearable style="width: 120px" :teleported="false">
            <el-option label="待派单" value="PENDING" />
            <el-option label="已派单" value="ASSIGNED" />
            <el-option label="处理中" value="IN_PROGRESS" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已关闭" value="CLOSED" />
            <el-option label="已取消" value="CANCELLED" />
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
        <vxe-column field="orderNo" :title="t('report.workOrderDetail.orderNo')" width="140" align="center">
          <template #default="{ row }"><span class="order-no">{{ row.orderNo }}</span></template>
        </vxe-column>
        <vxe-column field="orderTypeName" :title="t('report.workOrderDetail.orderTypeName')" width="80" align="center" />
        <vxe-column field="priorityName" :title="t('report.workOrderDetail.priorityName')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="{ 紧急: 'danger', 高: 'warning', 普通: 'info', 低: 'info' }[row.priorityName] || 'info'" size="small">{{ row.priorityName }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="statusName" :title="t('report.workOrderDetail.statusName')" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">{{ row.statusName }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="sourceName" :title="t('report.workOrderDetail.sourceName')" width="70" align="center" />
        <vxe-column field="buildingName" :title="t('report.workOrderDetail.buildingName')" width="80" />
        <vxe-column field="floorName" :title="t('report.workOrderDetail.floorName')" width="70" />
        <vxe-column field="shopName" :title="t('report.workOrderDetail.shopName')" min-width="100" />
        <vxe-column field="creatorName" :title="t('report.workOrderDetail.creatorName')" width="80" />
        <vxe-column field="assignedName" :title="t('report.workOrderDetail.assignedName')" width="80" />
        <vxe-column field="createTime" :title="t('report.workOrderDetail.createTime')" width="130" align="center" />
        <vxe-column field="completedTime" :title="t('report.workOrderDetail.completedTime')" width="130" align="center">
          <template #default="{ row }">{{ row.completedTime || '-' }}</template>
        </vxe-column>
        <vxe-column field="handlingHours" :title="t('report.workOrderDetail.handlingHours')" width="100" align="right">
          <template #default="{ row }">{{ row.handlingHours != null ? row.handlingHours + 'h' : '-' }}</template>
        </vxe-column>
        <vxe-column field="description" :title="t('report.workOrderDetail.description')" min-width="150">
          <template #default="{ row }">{{ row.description || '-' }}</template>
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
import { getWorkOrderDetail } from '@/api/report/index'
import { exportToExcel } from '@/utils/excelExport'

const { t } = useI18n()
const loading = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const filterRef = ref()
const tableHeight = ref(500)
const allData = ref([])
const orderType = ref(null)
const statusFilter = ref(null)
const queryParams = ref({ page: 1, size: 20 })

const pageData = computed(() => {
  const start = (queryParams.value.page - 1) * queryParams.value.size
  return allData.value.slice(start, start + queryParams.value.size)
})

const exportConfig = { types: ['csv', 'html'], modes: ['current', 'all'] }
const getStatusType = (s) => ({ PENDING: 'info', ASSIGNED: 'warning', IN_PROGRESS: '', COMPLETED: 'success', CLOSED: 'success', CANCELLED: 'info' })[s] || 'info'

const loadData = async (params = {}) => {
  loading.value = true
  try {
    const req = {}
    if (params.buildingId) req.buildingId = params.buildingId
    if (params.startDate) req.startDate = params.startDate
    if (params.endDate) req.endDate = params.endDate
    if (orderType.value) req.orderType = orderType.value
    if (statusFilter.value) req.status = statusFilter.value
    const res = await getWorkOrderDetail(req)
    if (res.code === 200) { allData.value = res.data || []; queryParams.value.page = 1 }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const handleSearch = (params) => { queryParams.value.page = 1; loadData(params) }
const handleExport = () => {
  if (!allData.value.length) { ElMessage.warning('暂无数据'); return }
  const columns = [
    { key: 'orderNo', title: t('report.workOrderDetail.orderNo') },
    { key: 'orderTypeName', title: t('report.workOrderDetail.orderTypeName') },
    { key: 'priorityName', title: t('report.workOrderDetail.priorityName') },
    { key: 'statusName', title: t('report.workOrderDetail.statusName') },
    { key: 'buildingName', title: t('report.workOrderDetail.buildingName') },
    { key: 'shopName', title: t('report.workOrderDetail.shopName') },
    { key: 'creatorName', title: t('report.workOrderDetail.creatorName') },
    { key: 'assignedName', title: t('report.workOrderDetail.assignedName') },
    { key: 'createTime', title: t('report.workOrderDetail.createTime') },
    { key: 'completedTime', title: t('report.workOrderDetail.completedTime') },
    { key: 'handlingHours', title: t('report.workOrderDetail.handlingHours') }
  ]
  exportToExcel(allData.value, columns, t('report.workOrderDetail.title'))
}
const handlePageChange = () => {}
const toggleFullscreen = () => { isFullscreen.value = !isFullscreen.value; tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500 }

onMounted(() => {
  nextTick(() => { if (tableRef.value && toolbarRef.value) tableRef.value.connect(toolbarRef.value) })
  loadData()
})
</script>

<style lang="scss" scoped>
.work-order-detail-page {
  padding: 16px;
  background: var(--bg-section);
  .table-container {
    background: var(--bg-card); border: 1px solid var(--border-base); border-radius: 8px; margin-bottom: 16px;
    .order-no { font-family: monospace; font-size: 12px; }
  }
}
</style>
