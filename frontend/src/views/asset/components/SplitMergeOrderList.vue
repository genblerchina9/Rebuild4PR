<template>
  <div class="split-merge-order-list">
    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="toolbar-row">
        <el-radio-group v-model="orderType" size="small" @change="handleTypeChange">
          <el-radio-button value="split">{{ t('asset.splitMerge.splitOrder') }}</el-radio-button>
          <el-radio-button value="merge">{{ t('asset.splitMerge.mergeOrder') }}</el-radio-button>
        </el-radio-group>
        <el-select v-model="statusFilter" :placeholder="t('asset.splitMerge.status')" clearable size="small" style="width: 120px; margin-left: 12px" :teleported="false" @change="loadData">
          <el-option value="DRAFT" :label="t('asset.splitMerge.status.DRAFT')" />
          <el-option value="PENDING" :label="t('asset.splitMerge.status.PENDING')" />
          <el-option value="APPROVED" :label="t('asset.splitMerge.status.APPROVED')" />
          <el-option value="EFFECTIVE" :label="t('asset.splitMerge.status.EFFECTIVE')" />
          <el-option value="CANCELLED" :label="t('asset.splitMerge.status.CANCELLED')" />
        </el-select>
      </div>
      <div class="toolbar-actions">
        <el-button size="default" type="primary" @click="emit('create-split')">
          {{ t('asset.splitMerge.createSplit') }}
        </el-button>
        <el-button size="default" type="success" @click="emit('create-merge')">
          {{ t('asset.splitMerge.createMerge') }}
        </el-button>
      </div>
    </div>

    <!-- 表格 -->
    <el-table :data="tableData" v-loading="loading" border size="small" style="width: 100%">
      <el-table-column :label="t('asset.splitMerge.orderNo')" prop="orderNo" width="160" />
      <el-table-column :label="t('asset.table.columnStatus')" width="90">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ t('asset.splitMerge.status.' + row.status) || row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('asset.splitMerge.effectiveDate')" prop="effectiveDate" width="120" />
      <el-table-column :label="t('asset.splitMerge.reason')" prop="reason" show-overflow-tooltip />
      <el-table-column :label="t('asset.table.columnCreateTime')" prop="createTime" width="160" />
      <el-table-column :label="t('common.action')" width="220" fixed="right">
        <template #default="{ row }">
          <el-button link size="small" @click="viewDetail(row)">{{ t('common.detail') }}</el-button>
          <el-button v-if="row.status === 'DRAFT'" link size="small" type="primary" @click="handleSubmit(row)">{{ t('asset.splitMerge.actions.submit') }}</el-button>
          <el-button v-if="row.status === 'DRAFT'" link size="small" @click="handleDelete(row)">{{ t('common.delete') }}</el-button>
          <el-button v-if="row.status === 'PENDING'" link size="small" type="success" @click="handleApprove(row)">{{ t('asset.splitMerge.actions.approve') }}</el-button>
          <el-button v-if="row.status === 'PENDING'" link size="small" type="danger" @click="handleReject(row)">{{ t('asset.splitMerge.actions.reject') }}</el-button>
          <el-button v-if="row.status === 'DRAFT' || row.status === 'PENDING'" link size="small" type="warning" @click="handleCancel(row)">{{ t('asset.splitMerge.actions.cancel') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrapper">
      <el-pagination
        v-model:current-page="pagination.current"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        size="small"
        @change="loadData"
      />
    </div>

    <!-- 详情弹窗 -->
    <SplitMergeOrderDetail ref="detailRef" :order-type="orderType" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSplitOrderPage, submitSplitOrder, approveSplitOrder, rejectSplitOrder, cancelSplitOrder, deleteSplitOrder } from '@/api/asset/splitOrder'
import { getMergeOrderPage, submitMergeOrder, approveMergeOrder, rejectMergeOrder, cancelMergeOrder, deleteMergeOrder } from '@/api/asset/mergeOrder'
import SplitMergeOrderDetail from './SplitMergeOrderDetail.vue'

const { t } = useI18n()
const props = defineProps({
  floorId: { type: [String, Number], default: null }
})

const emit = defineEmits(['create-split', 'create-merge'])

const orderType = ref('split')
const statusFilter = ref('')
const loading = ref(false)
const tableData = ref([])
const pagination = ref({ current: 1, size: 10, total: 0 })
const detailRef = ref(null)

const statusTagType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', APPROVED: 'success', EFFECTIVE: '', CANCELLED: 'danger' }
  return map[status] || 'info'
}

function handleTypeChange() {
  pagination.value.current = 1
  loadData()
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      current: pagination.value.current,
      size: pagination.value.size,
      status: statusFilter.value || undefined
    }
    if (props.floorId) params.floorId = props.floorId
    const api = orderType.value === 'split' ? getSplitOrderPage : getMergeOrderPage
    const res = await api(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      pagination.value.total = res.data?.total || 0
    }
  } catch (error) {
    console.error('Load orders failed', error)
  } finally {
    loading.value = false
  }
}

function viewDetail(row) {
  detailRef.value?.open(row.id, orderType.value)
}

async function handleSubmit(row) {
  try {
    const api = orderType.value === 'split' ? submitSplitOrder : submitMergeOrder
    const res = await api(row.id)
    if (res.code === 200) {
      ElMessage.success(t('common.addSuccess'))
      loadData()
    } else {
      throw new Error(res.message)
    }
  } catch (error) {
    ElMessage.error(error.message || t('common.deleteFailed'))
  }
}

async function handleApprove(row) {
  try {
    const api = orderType.value === 'split' ? approveSplitOrder : approveMergeOrder
    const res = await api(row.id)
    if (res.code === 200) {
      ElMessage.success(t('common.addSuccess'))
      loadData()
    } else {
      throw new Error(res.message)
    }
  } catch (error) {
    ElMessage.error(error.message || t('common.deleteFailed'))
  }
}

async function handleReject(row) {
  try {
    const api = orderType.value === 'split' ? rejectSplitOrder : rejectMergeOrder
    const res = await api(row.id)
    if (res.code === 200) {
      ElMessage.success(t('common.addSuccess'))
      loadData()
    } else {
      throw new Error(res.message)
    }
  } catch (error) {
    ElMessage.error(error.message || t('common.deleteFailed'))
  }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.deleteTitle'), { type: 'warning' })
    const api = orderType.value === 'split' ? cancelSplitOrder : cancelMergeOrder
    const res = await api(row.id)
    if (res.code === 200) {
      ElMessage.success(t('common.addSuccess'))
      loadData()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.deleteTitle'), { type: 'warning' })
    const api = orderType.value === 'split' ? deleteSplitOrder : deleteMergeOrder
    const res = await api(row.id)
    if (res.code === 200) {
      ElMessage.success(t('common.deleteSuccess'))
      loadData()
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || t('common.deleteFailed'))
    }
  }
}

onMounted(() => { loadData() })

defineExpose({ loadData })
</script>

<style scoped lang="scss">
.split-merge-order-list { padding: 8px 0; }
.toolbar {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}
.toolbar-row { display: flex; align-items: center; }
.toolbar-actions {
  display: flex;
  gap: 8px;
}
.pagination-wrapper { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>
