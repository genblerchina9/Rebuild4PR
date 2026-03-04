<template>
  <div class="amendment-panel">
    <!-- 变更列表 -->
    <div v-if="!showDetail">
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

    <!-- 变更详情/编辑 -->
    <div v-else>
      <div class="panel-header">
        <el-button size="small" @click="handleBackToList">
          <Icon name="ArrowLeft" :size="14" style="margin-right: 4px;" />
          {{ t('merchant.contract.backToList') }}
        </el-button>
        <span class="amendment-no">{{ currentAmendment.amendmentNo }}</span>
        <el-tag :type="getAmendmentStatusType(currentAmendment.status)" size="small">
          {{ getAmendmentStatusLabel(currentAmendment.status) }}
        </el-tag>
        <div class="header-actions">
          <template v-if="currentAmendment.status === 'DRAFT' && isEditing">
            <el-button size="small" @click="isEditing = false">{{ t('merchant.contract.revoke') }}</el-button>
            <el-button type="primary" size="small" :loading="saving" @click="handleSaveAmendment">
              {{ t('merchant.contract.saveDraft') }}
            </el-button>
            <el-button type="success" size="small" @click="handleSubmitAmendment">
              {{ t('merchant.contract.submitAmendment') }}
            </el-button>
          </template>
          <template v-else-if="currentAmendment.status === 'DRAFT'">
            <el-button type="primary" size="small" @click="isEditing = true">{{ t('common.edit') }}</el-button>
          </template>
        </div>
      </div>

      <el-form :model="editForm" label-width="100px" class="amendment-form">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.amendmentType')">
              <el-select
                v-model="editForm.amendmentType"
                :disabled="!isEditing"
                :placeholder="t('common.selectPlaceholder')"
                :teleported="false"
                style="width: 100%"
              >
                <el-option :label="t('merchant.contract.amendmentTypeRent')" value="RENT" />
                <el-option :label="t('merchant.contract.amendmentTypeRate')" value="RATE" />
                <el-option :label="t('merchant.contract.amendmentTypeTerm')" value="TERM" />
                <el-option :label="t('merchant.contract.amendmentTypeFee')" value="FEE" />
                <el-option :label="t('merchant.contract.amendmentTypeComprehensive')" value="COMPREHENSIVE" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.effectiveDate')">
              <el-date-picker
                v-model="editForm.effectiveDate"
                type="date"
                value-format="YYYY-MM-DD"
                :disabled="!isEditing"
                :placeholder="t('common.selectPlaceholder')"
                :teleported="false"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('merchant.contract.amendmentReason')">
          <el-input
            v-model="editForm.reason"
            type="textarea"
            :rows="2"
            :disabled="!isEditing"
            :placeholder="t('merchant.contract.amendmentReasonPlaceholder')"
          />
        </el-form-item>

        <!-- 可变更字段 -->
        <el-divider content-position="left">{{ t('merchant.contract.amendmentFields') }}</el-divider>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.standardRent')">
              <el-input-number
                v-model="afterData.standardRent"
                :disabled="!isEditing"
                :precision="2"
                :min="0"
                :controls="false"
                style="width: 100%"
                :placeholder="originalHint('standardRent')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.commissionRate')">
              <el-input-number
                v-model="afterData.commissionRate"
                :disabled="!isEditing"
                :precision="2"
                :min="0"
                :max="100"
                :controls="false"
                style="width: 100%"
                :placeholder="originalHint('commissionRate')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.guaranteedAmount')">
              <el-input-number
                v-model="afterData.guaranteedAmount"
                :disabled="!isEditing"
                :precision="2"
                :min="0"
                :controls="false"
                style="width: 100%"
                :placeholder="originalHint('guaranteedAmount')"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.managementFee')">
              <el-input-number
                v-model="afterData.managementFee"
                :disabled="!isEditing"
                :precision="2"
                :min="0"
                :controls="false"
                style="width: 100%"
                :placeholder="originalHint('managementFee')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.promotionFund')">
              <el-input-number
                v-model="afterData.promotionFund"
                :disabled="!isEditing"
                :precision="2"
                :min="0"
                :controls="false"
                style="width: 100%"
                :placeholder="originalHint('promotionFund')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.annualIncreaseRate')">
              <el-input-number
                v-model="afterData.annualIncreaseRate"
                :disabled="!isEditing"
                :precision="2"
                :min="0"
                :max="100"
                :controls="false"
                style="width: 100%"
                :placeholder="originalHint('annualIncreaseRate')"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.contractEnd')">
              <el-date-picker
                v-model="afterData.contractEnd"
                type="date"
                value-format="YYYY-MM-DD"
                :disabled="!isEditing"
                :teleported="false"
                style="width: 100%"
                :placeholder="originalHint('contractEnd')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('merchant.contract.paymentMethod')">
              <el-select
                v-model="afterData.paymentMethod"
                :disabled="!isEditing"
                :teleported="false"
                clearable
                style="width: 100%"
                :placeholder="originalHint('paymentMethod')"
              >
                <el-option label="月付" value="MONTHLY" />
                <el-option label="季付" value="QUARTERLY" />
                <el-option label="半年付" value="SEMI_ANNUAL" />
                <el-option label="年付" value="ANNUAL" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item :label="t('merchant.contract.specialTerms')">
          <el-input
            v-model="afterData.specialTerms"
            type="textarea"
            :rows="3"
            :disabled="!isEditing"
            :placeholder="originalHint('specialTerms')"
          />
        </el-form-item>

        <!-- 变更摘要 -->
        <div v-if="currentAmendment.changeSummary" class="change-summary">
          <el-tag type="info" size="small" style="margin-right: 8px;">{{ t('merchant.contract.changeSummary') }}</el-tag>
          {{ currentAmendment.changeSummary }}
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { createAmendment, updateAmendment, getAmendmentDetail, getAmendmentList, submitAmendment, deleteAmendment } from '@/api/merchant/contractAmendment'

const { t } = useI18n()

const props = defineProps({
  contractId: { type: [String, Number], default: null },
  contractStatus: { type: String, default: '' },
  contractData: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['refresh'])

const loading = ref(false)
const saving = ref(false)
const amendments = ref([])
const showDetail = ref(false)
const isEditing = ref(false)
const currentAmendment = ref({})

const editForm = reactive({
  amendmentType: 'COMPREHENSIVE',
  reason: '',
  effectiveDate: null
})

const afterData = reactive({
  standardRent: null,
  commissionRate: null,
  guaranteedAmount: null,
  managementFee: null,
  promotionFund: null,
  annualIncreaseRate: null,
  contractEnd: null,
  paymentMethod: null,
  specialTerms: null
})

const originalHint = (field) => {
  const val = props.contractData?.[field]
  if (val == null) return t('common.inputPlaceholder')
  return String(val)
}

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

const handleCreateAmendment = async () => {
  try {
    await ElMessageBox.confirm(t('merchant.contract.createAmendmentConfirm'), t('merchant.contract.confirmAction'), { type: 'warning' })
    const res = await createAmendment(props.contractId)
    ElMessage.success(t('merchant.contract.createAmendmentSuccess'))
    // 打开编辑
    currentAmendment.value = res.data
    resetAfterData()
    editForm.amendmentType = res.data.amendmentType || 'COMPREHENSIVE'
    editForm.reason = res.data.reason || ''
    editForm.effectiveDate = res.data.effectiveDate || null
    showDetail.value = true
    isEditing.value = true
    loadAmendments()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || t('common.operationFailed'))
    }
  }
}

const handleViewDetail = async (row) => {
  try {
    const res = await getAmendmentDetail(row.id)
    currentAmendment.value = res.data
    editForm.amendmentType = res.data.amendmentType || 'COMPREHENSIVE'
    editForm.reason = res.data.reason || ''
    editForm.effectiveDate = res.data.effectiveDate || null
    // 解析 afterData
    resetAfterData()
    if (res.data.afterData) {
      try {
        const parsed = JSON.parse(res.data.afterData)
        Object.keys(afterData).forEach(key => {
          if (parsed[key] !== undefined) {
            afterData[key] = parsed[key]
          }
        })
      } catch (e) {
        console.error('解析变更数据失败:', e)
      }
    }
    showDetail.value = true
    isEditing.value = false
  } catch (e) {
    ElMessage.error(e.message || t('common.loadFailed'))
  }
}

const handleEditAmendment = (row) => {
  handleViewDetail(row).then(() => {
    isEditing.value = true
  })
}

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

const handleSaveAmendment = async () => {
  saving.value = true
  try {
    // 构建 afterData JSON（只包含有值的字段）
    const afterDataObj = {}
    Object.keys(afterData).forEach(key => {
      if (afterData[key] != null && afterData[key] !== '') {
        afterDataObj[key] = afterData[key]
      }
    })

    const payload = {
      id: currentAmendment.value.id,
      amendmentType: editForm.amendmentType,
      reason: editForm.reason,
      effectiveDate: editForm.effectiveDate,
      afterData: Object.keys(afterDataObj).length > 0 ? JSON.stringify(afterDataObj) : null
    }

    await updateAmendment(payload)
    ElMessage.success(t('merchant.contract.updateAmendmentSuccess'))
    // 重新加载详情
    const res = await getAmendmentDetail(currentAmendment.value.id)
    currentAmendment.value = res.data
    isEditing.value = false
    loadAmendments()
  } catch (e) {
    ElMessage.error(e.message || t('common.saveFailed'))
  } finally {
    saving.value = false
  }
}

const handleSubmitAmendment = async () => {
  try {
    // 先保存
    await handleSaveAmendment()
    // 再提交
    await ElMessageBox.confirm(t('merchant.contract.submitAmendmentConfirm'), t('merchant.contract.confirmAction'), { type: 'warning' })
    await submitAmendment(currentAmendment.value.id)
    ElMessage.success(t('merchant.contract.submitAmendmentSuccess'))
    // 重新加载
    const res = await getAmendmentDetail(currentAmendment.value.id)
    currentAmendment.value = res.data
    isEditing.value = false
    loadAmendments()
    emit('refresh')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || t('common.operationFailed'))
  }
}

const handleBackToList = () => {
  showDetail.value = false
  isEditing.value = false
  currentAmendment.value = {}
  resetAfterData()
}

const resetAfterData = () => {
  Object.keys(afterData).forEach(key => {
    afterData[key] = null
  })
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

    .amendment-no {
      font-weight: 600;
      font-size: 14px;
    }

    .header-actions {
      margin-left: auto;
      display: flex;
      gap: 8px;
    }
  }

  .empty-tip {
    text-align: center;
    padding: 40px 0;
    color: var(--el-text-color-placeholder);
  }

  .amendment-form {
    margin-top: 16px;
  }

  .change-summary {
    padding: 12px 16px;
    background: var(--el-fill-color-light);
    border-radius: 4px;
    font-size: 13px;
    color: var(--el-text-color-regular);
  }
}
</style>
