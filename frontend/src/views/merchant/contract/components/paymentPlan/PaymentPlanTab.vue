<template>
  <div class="payment-plan">
    <!-- 工具栏 -->
    <div class="plan-toolbar">
      <div class="toolbar-left">
        <span class="toolbar-title">{{ t('merchant.contract.paymentPlan.title') }}</span>
        <span class="toolbar-hint" v-if="summary">
          {{ t('merchant.contract.paymentPlan.totalPlan') }}: {{ summary.totalCount || 0 }}
          | {{ t('merchant.contract.paymentPlan.totalAmount') }}: ¥{{ formatAmount(summary.totalAmount) }}
          | {{ t('merchant.contract.paymentPlan.paidAmount') }}: ¥{{ formatAmount(summary.paidAmount) }}
        </span>
      </div>
      <div class="toolbar-right">
        <el-button
          type="primary"
          :disabled="!isEditing"
          :loading="generating"
          @click="handleGenerate"
        >
          <Icon name="RefreshCw" :size="14" />
          {{ t('merchant.contract.paymentPlan.generatePlan') }}
        </el-button>
        <el-button
          :disabled="planList.length === 0"
          @click="handleExport"
        >
          <Icon name="Download" :size="14" />
          {{ t('common.export') }}
        </el-button>
      </div>
    </div>

    <!-- 逾期提醒 -->
    <div class="overdue-alert" v-if="overdueCount > 0">
      <Icon name="AlertTriangle" :size="16" />
      <span>{{ t('merchant.contract.paymentPlan.overdueAlert', { count: overdueCount }) }}</span>
      <el-button type="warning" size="small" @click="showOverdueOnly = !showOverdueOnly">
        {{ showOverdueOnly ? t('merchant.contract.paymentPlan.showAll') : t('merchant.contract.paymentPlan.showOverdue') }}
      </el-button>
    </div>

    <!-- 计划列表 -->
    <el-table
      :data="filteredPlanList"
      v-loading="loading"
      border
      class="plan-table"
    >
      <el-table-column prop="periodNum" :label="t('merchant.contract.paymentPlan.periodNum')" width="70" align="center" />
      <el-table-column prop="billDate" :label="t('merchant.contract.paymentPlan.billDate')" width="110" align="center">
        <template #default="{ row }">
          {{ row.billDate || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="dueDate" :label="t('merchant.contract.paymentPlan.dueDate')" width="110" align="center">
        <template #default="{ row }">
          <span :class="{ 'text-danger': isOverdue(row) }">
            {{ row.dueDate || '-' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="periodStart" :label="t('merchant.contract.paymentPlan.periodRange')" width="200">
        <template #default="{ row }">
          {{ row.periodStart }} ~ {{ row.periodEnd }}
        </template>
      </el-table-column>
      <el-table-column prop="planAmount" :label="t('merchant.contract.paymentPlan.planAmount')" width="120" align="right">
        <template #default="{ row }">
          ¥{{ formatAmount(row.planAmount) }}
        </template>
      </el-table-column>
      <el-table-column prop="paidAmount" :label="t('merchant.contract.paymentPlan.paidAmount')" width="120" align="right">
        <template #default="{ row }">
          ¥{{ formatAmount(row.paidAmount) }}
        </template>
      </el-table-column>
      <el-table-column prop="lateFeeAmount" :label="t('merchant.contract.paymentPlan.lateFee')" width="100" align="right">
        <template #default="{ row }">
          <span v-if="row.lateFeeAmount > 0" class="text-warning">
            ¥{{ formatAmount(row.lateFeeAmount) }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="overdueDays" :label="t('merchant.contract.paymentPlan.overdueDays')" width="80" align="center">
        <template #default="{ row }">
          <span v-if="row.overdueDays > 0" class="text-danger">
            {{ row.overdueDays }}{{ t('merchant.contract.paymentPlan.days') }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="t('common.status')" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusTagType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="80" fixed="right" align="center">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button
              v-if="row.status !== 'PAID'"
              link
              type="primary"
              size="small"
              :disabled="!isEditing"
              @click="handlePay(row)"
            >
              {{ t('merchant.contract.paymentPlan.registerPay') }}
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 收款登记对话框 -->
    <el-dialog
      v-model="payDialogVisible"
      :title="t('merchant.contract.paymentPlan.registerPayTitle')"
      width="400px"
      :close-on-click-modal="false"
    >
      <el-form :model="payForm" label-width="100px" v-if="currentPlan">
        <el-form-item :label="t('merchant.contract.paymentPlan.planAmount')">
          <span>¥{{ formatAmount(currentPlan.planAmount) }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.contract.paymentPlan.unpaidAmount')">
          <span class="text-danger">¥{{ formatAmount(unpaidAmount) }}</span>
        </el-form-item>
        <el-form-item v-if="currentPlan.lateFeeAmount > 0" :label="t('merchant.contract.paymentPlan.lateFee')">
          <span class="text-warning">¥{{ formatAmount(currentPlan.lateFeeAmount) }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.contract.paymentPlan.inputPayAmount')" required>
          <el-input-number
            v-model="payForm.paidAmount"
            :min="0"
            :max="Number(unpaidAmount) + Number(currentPlan.lateFeeAmount || 0)"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.contract.paymentPlan.inputLateFee')">
          <el-input-number
            v-model="payForm.lateFeeAmount"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="paying" @click="submitPay">{{ t('common.confirm') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'

const { t } = useI18n()

const props = defineProps({
  contractId: { type: [String, Number], default: null },
  isEditing: { type: Boolean, default: false }
})

// 状态
const loading = ref(false)
const generating = ref(false)
const paying = ref(false)
const planList = ref([])
const summary = ref(null)
const showOverdueOnly = ref(false)

// 收款登记
const payDialogVisible = ref(false)
const currentPlan = ref(null)
const payForm = ref({
  paidAmount: 0,
  lateFeeAmount: 0
})

// 计算逾期数量
const overdueCount = computed(() => {
  return planList.value.filter(p => p.status === 'OVERDUE').length
})

// 过滤后的列表
const filteredPlanList = computed(() => {
  if (showOverdueOnly.value) {
    return planList.value.filter(p => p.status === 'OVERDUE')
  }
  return planList.value
})

// 未付金额
const unpaidAmount = computed(() => {
  if (!currentPlan.value) return 0
  const plan = currentPlan.value
  return (plan.planAmount - (plan.paidAmount || 0)).toFixed(2)
})

// 格式化金额
const formatAmount = (amount) => {
  if (amount === null || amount === undefined) return '0.00'
  return Number(amount).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// 判断是否逾期
const isOverdue = (row) => {
  return row.status === 'OVERDUE' || (row.dueDate && new Date(row.dueDate) < new Date() && row.status !== 'PAID')
}

// 获取状态标签类型
const getStatusTagType = (status) => {
  const types = {
    PENDING: 'info',
    PAID: 'success',
    PARTIAL: 'warning',
    OVERDUE: 'danger'
  }
  return types[status] || 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const labels = {
    PENDING: t('merchant.contract.paymentPlan.statusPending'),
    PAID: t('merchant.contract.paymentPlan.statusPaid'),
    PARTIAL: t('merchant.contract.paymentPlan.statusPartial'),
    OVERDUE: t('merchant.contract.paymentPlan.statusOverdue')
  }
  return labels[status] || status
}

// 加载计划列表
const loadPlanList = async () => {
  if (!props.contractId) return

  loading.value = true
  try {
    const [planRes, summaryRes] = await Promise.all([
      paymentPlanApi.getByContractId(props.contractId),
      paymentPlanApi.getPlanSummary(props.contractId)
    ])

    if (planRes.code === 200) {
      planList.value = planRes.data || []
    }
    if (summaryRes.code === 200) {
      summary.value = summaryRes.data
    }
  } catch (error) {
    console.error('Load payment plan failed:', error)
  } finally {
    loading.value = false
  }
}

// 生成计划
const handleGenerate = async () => {
  try {
    await ElMessageBox.confirm(
      t('merchant.contract.paymentPlan.generateConfirm'),
      t('common.tip'),
      { type: 'warning' }
    )

    generating.value = true
    const response = await paymentPlanApi.generatePaymentPlan(props.contractId)
    if (response.code === 200) {
      ElMessage.success(t('merchant.contract.paymentPlan.generateSuccess'))
      loadPlanList()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Generate payment plan failed:', error)
      ElMessage.error(t('common.operationFailed'))
    }
  } finally {
    generating.value = false
  }
}

// 导出
const handleExport = () => {
  // TODO: 实现导出功能
  ElMessage.info(t('common.featureComingSoon'))
}

// 收款登记
const handlePay = (row) => {
  currentPlan.value = row
  payForm.value = {
    paidAmount: Number(row.planAmount) - Number(row.paidAmount || 0),
    lateFeeAmount: row.lateFeeAmount || 0
  }
  payDialogVisible.value = true
}

// 提交收款
const submitPay = async () => {
  if (!currentPlan.value) return

  paying.value = true
  try {
    const response = await paymentPlanApi.registerPayment(
      currentPlan.value.id,
      payForm.value.paidAmount,
      payForm.value.lateFeeAmount
    )
    if (response.code === 200) {
      ElMessage.success(t('merchant.contract.paymentPlan.paySuccess'))
      payDialogVisible.value = false
      loadPlanList()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Register payment failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    paying.value = false
  }
}

// 暴露方法
defineExpose({
  loadPlanList
})

// 监听 contractId 变化
watch(
  () => props.contractId,
  (val) => {
    if (val) {
      loadPlanList()
    }
  },
  { immediate: true }
)

onMounted(() => {
  if (props.contractId) {
    loadPlanList()
  }
})
</script>

<style lang="scss" scoped>
.payment-plan {
  .plan-toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: var(--bg-section);
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    margin-bottom: 16px;

    .toolbar-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .toolbar-title {
        font-size: 15px;
        font-weight: 600;
        color: #1e293b;
      }

      .toolbar-hint {
        font-size: 13px;
        color: var(--text-secondary);
      }
    }

    .toolbar-right {
      display: flex;
      align-items: center;
      gap: 8px;
    }
  }

  .overdue-alert {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 16px;
    background: var(--bg-warning-light);
    border: 1px solid #fcd34d;
    border-radius: 6px;
    margin-bottom: 16px;
    color: #92400e;
    font-size: 13px;
  }

  .plan-table {
    .text-danger {
      color: #ef4444;
      font-weight: 500;
    }

    .text-warning {
      color: #f59e0b;
      font-weight: 500;
    }
  }

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }
}
</style>
