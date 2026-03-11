<template>
  <div class="amendment-panel">
    <!-- 变更列表 -->
    <div class="panel-header">
      <el-button
        type="primary"
        plain
        size="small"
        :icon="Plus"
        @click="handleCreateAmendment"
        v-hasPermi="['merchant:contract:edit']"
        :disabled="contractStatus !== 'ACTIVE'"
      >{{ t('merchant.contract.createAmendment') }}</el-button>
    </div>

    <el-table :data="amendments" border stripe size="small" v-loading="loading">
      <el-table-column :label="t('merchant.contract.amendmentNo')" prop="amendmentNo" width="200" show-overflow-tooltip />
      <el-table-column :label="t('merchant.contract.amendmentType')" prop="amendmentType" width="120" align="center">
        <template #default="{ row }">
          {{ getAmendmentTypeLabel(row.amendmentType) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.amendmentReason')" prop="reason" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.reason || '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.effectiveDate')" prop="effectiveDate" width="120" align="center">
        <template #default="{ row }">
          {{ row.effectiveDate || '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.amendmentStatus')" prop="status" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getAmendmentStatusType(row.status)" size="small">
            {{ getAmendmentStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" prop="createTime" width="170" align="center">
        <template #default="{ row }">
          {{ formatDate(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="160" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="handleViewDetail(row)">
            {{ t('common.view') }}
          </el-button>
          <el-button
            v-if="row.status === 'DRAFT'"
            link type="primary" size="small"
            @click="handleEditAmendment(row)"
          >{{ t('common.edit') }}</el-button>
          <el-button
            v-if="row.status === 'DRAFT'"
            link type="danger" size="small"
            @click="handleDeleteAmendment(row)"
          >{{ t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="amendments.length === 0 && !loading" class="empty-tip">
      {{ t('common.noData') }}
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { createAmendment, getAmendmentList, deleteAmendment } from '@/api/merchant/contractAmendment'

const { t } = useI18n()
const router = useRouter()

const props = defineProps({
  contractId: { type: [String, Number], default: null },
  contractStatus: { type: String, default: '' },
  contractData: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['refresh'])

const loading = ref(false)
const amendments = ref([])

const getAmendmentTypeLabel = (type) => {
  const map = {
    RENT: t('merchant.contract.amendmentTypeRent'),
    RATE: t('merchant.contract.amendmentTypeRate'),
    TERM: t('merchant.contract.amendmentTypeTerm'),
    FEE: t('merchant.contract.amendmentTypeFee'),
    COMPREHENSIVE: t('merchant.contract.amendmentTypeComprehensive')
  }
  return map[type] || type
}

const getAmendmentStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

const getAmendmentStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.contract.amendmentStatusDraft'),
    PENDING: t('merchant.contract.amendmentStatusPending'),
    APPROVED: t('merchant.contract.amendmentStatusApproved'),
    REJECTED: t('merchant.contract.amendmentStatusRejected')
  }
  return map[status] || status
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

const loadAmendments = async () => {
  if (!props.contractId) return
  loading.value = true
  try {
    const res = await getAmendmentList(props.contractId)
    amendments.value = res.data || []
  } catch (e) {
    console.error('加载变更列表失败:', e)
  } finally {
    loading.value = false
  }
}

// 创建变更 - 跳转到变更页面
const handleCreateAmendment = () => {
  router.push(`/contract/amend/${props.contractId}`)
}

// 查看详情 - 跳转到变更页面
const handleViewDetail = (row) => {
  router.push(`/contract/amend/${props.contractId}`)
}

// 编辑变更 - 跳转到变更页面
const handleEditAmendment = (row) => {
  router.push(`/contract/amend/${props.contractId}`)
}

// 删除变更
const handleDeleteAmendment = async (row) => {
  try {
    await ElMessageBox.confirm(t('merchant.contract.deleteAmendmentConfirm'), t('common.deleteTitle'), { type: 'warning' })
    await deleteAmendment(row.id)
    ElMessage.success(t('merchant.contract.deleteAmendmentSuccess'))
    loadAmendments()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.deleteFailed'))
  }
}

watch(() => props.contractId, () => {
  if (props.contractId) {
    loadAmendments()
  }
}, { immediate: true })

defineExpose({ loadAmendments })
</script>

<style scoped lang="scss">
.amendment-panel {
  .panel-header {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
  }

  .empty-tip {
    text-align: center;
    padding: 40px 0;
    color: var(--el-text-color-placeholder);
  }
}
</style>
