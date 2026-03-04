<template>
  <div class="termination-panel">
    <div v-if="loading" v-loading="loading" style="min-height: 200px"></div>

    <template v-else-if="terminations.length === 0">
      <el-empty :description="t('merchant.termination.noRecord')" />
    </template>

    <template v-else>
      <div v-for="item in terminations" :key="item.id" class="termination-card">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <div class="header-left">
                <span class="termination-no">{{ item.terminationNo }}</span>
                <el-tag :type="statusType(item.status)" size="small">
                  {{ statusLabel(item.status) }}
                </el-tag>
                <el-tag size="small" class="type-tag">
                  {{ item.terminationType === 'EARLY_TERMINATION' ? t('merchant.termination.earlyTermination') : t('merchant.termination.normalExpiry') }}
                </el-tag>
              </div>
              <div class="header-actions">
                <el-button
                  v-if="item.status === 'DRAFT'"
                  type="primary"
                  size="small"
                  :loading="submitting"
                  @click="handleSubmit(item)"
                  v-hasPermi="['merchant:termination:submit']"
                >{{ t('merchant.termination.submitApproval') }}</el-button>
                <el-button
                  v-if="item.status === 'DRAFT'"
                  type="danger"
                  size="small"
                  @click="handleDelete(item)"
                  v-hasPermi="['merchant:termination:delete']"
                >{{ t('common.delete') }}</el-button>
              </div>
            </div>
          </template>

          <el-descriptions :column="3" size="small" border>
            <el-descriptions-item :label="t('merchant.termination.exitDate')">
              {{ item.exitDate }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.termination.contractEnd')">
              {{ item.contractEndDate }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.termination.exitReason')">
              {{ reasonLabel(item.exitReason) }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.termination.createBy')">
              {{ item.createBy }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.termination.createTime')">
              {{ item.createTime }}
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.termination.approvalStatus')">
              <el-tag v-if="item.approvalStatus" :type="approvalType(item.approvalStatus)" size="small">
                {{ item.approvalStatus }}
              </el-tag>
              <span v-else>—</span>
            </el-descriptions-item>
          </el-descriptions>

          <!-- 费用结算 -->
          <div class="settlement-section">
            <TerminationSettlement
              v-if="settlementData[item.id]"
              :data="settlementData[item.id]"
            />
            <el-button
              v-else
              size="small"
              @click="loadSettlement(item)"
            >{{ t('merchant.termination.viewSettlement') }}</el-button>
          </div>

          <div v-if="item.remark" class="remark-section">
            <span class="label">{{ t('merchant.termination.remark') }}：</span>
            {{ item.remark }}
          </div>
        </el-card>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTerminationByContract, deleteTermination, submitTermination, getSettlement } from '@/api/merchant/contractTermination'
import TerminationSettlement from './TerminationSettlement.vue'

const { t } = useI18n()
const emit = defineEmits(['refresh'])

const props = defineProps({
  contractId: { type: [String, Number], default: null }
})

const loading = ref(false)
const submitting = ref(false)
const terminations = ref([])
const settlementData = reactive({})

const loadData = async () => {
  if (!props.contractId) return
  loading.value = true
  try {
    const res = await getTerminationByContract(props.contractId)
    if (res.code === 200) {
      terminations.value = res.data || []
    }
  } catch (e) {
    console.error('加载退场记录失败', e)
  } finally {
    loading.value = false
  }
}

const loadSettlement = async (item) => {
  try {
    const res = await getSettlement(item.id)
    if (res.code === 200) {
      settlementData[item.id] = res.data
    }
  } catch (e) {
    ElMessage.error('加载结算信息失败')
  }
}

const handleSubmit = async (item) => {
  try {
    await ElMessageBox.confirm(
      '提交后将进入审批流程（招商确认→财务结算确认→运营交还确认），确认提交？',
      '提交退场审批',
      { type: 'warning' }
    )
  } catch {
    return
  }
  submitting.value = true
  try {
    const res = await submitTermination(item.id)
    if (res.code === 200) {
      ElMessage.success('已提交审批')
      loadData()
      emit('refresh')
    } else {
      ElMessage.error(res.msg || '提交失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (item) => {
  try {
    await ElMessageBox.confirm('确定删除该退场申请？', '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    const res = await deleteTermination(item.id)
    if (res.code === 200) {
      ElMessage.success('已删除')
      loadData()
    } else {
      ElMessage.error(res.msg || '删除失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '删除失败')
  }
}

const statusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', COMPLETED: 'success', CANCELLED: 'danger' }
  return map[status] || 'info'
}

const statusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.termination.statusDraft'),
    PENDING: t('merchant.termination.statusPending'),
    COMPLETED: t('merchant.termination.statusCompleted'),
    CANCELLED: t('merchant.termination.statusCancelled')
  }
  return map[status] || status
}

const approvalType = (status) => {
  const map = { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

const reasonLabel = (reason) => {
  const map = {
    CONTRACT_EXPIRED: '合同到期',
    BREACH: '违约',
    NEGOTIATED: '协商解除',
    OTHER: '其他'
  }
  return map[reason] || reason || '—'
}

watch(() => props.contractId, loadData, { immediate: true })

defineExpose({ refresh: loadData })
</script>

<style scoped>
.termination-panel {
  padding: 8px 0;
}
.termination-card {
  margin-bottom: 16px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.termination-no {
  font-weight: 600;
  font-size: 14px;
}
.settlement-section {
  margin-top: 12px;
}
.remark-section {
  margin-top: 12px;
  font-size: 13px;
  color: var(--el-text-color-regular);
}
.remark-section .label {
  font-weight: 500;
}
</style>
