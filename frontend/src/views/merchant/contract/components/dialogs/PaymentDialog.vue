<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.paymentPlan.registerPayTitle')"
    width="480px"
    :close-on-click-modal="false"
  >
    <div v-if="plan" class="payment-dialog-content">
      <!-- 账单信息 -->
      <div class="plan-info">
        <div class="info-row">
          <span class="label">{{ t('merchant.billing.billNo') }}:</span>
          <span class="value bill-no">{{ plan.billNo || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="label">{{ t('merchant.paymentPlan.periodNum') }}:</span>
          <span class="value">{{ plan.periodNum }}</span>
        </div>
        <div class="info-row">
          <span class="label">{{ t('merchant.paymentPlan.dueDate') }}:</span>
          <span class="value" :class="{ 'text-danger': isOverdue }">{{ plan.dueDate }}</span>
        </div>
      </div>

      <el-divider />

      <!-- 金额信息 -->
      <div class="amount-info">
        <div class="amount-row">
          <span class="label">{{ t('merchant.paymentPlan.planAmount') }}:</span>
          <span class="value">{{ formatMoney(plan.planAmount) }}</span>
        </div>
        <div class="amount-row">
          <span class="label">{{ t('merchant.paymentPlan.paidAmountLabel') }}:</span>
          <span class="value text-success">{{ formatMoney(plan.paidAmount || 0) }}</span>
        </div>
        <div class="amount-row highlight">
          <span class="label">{{ t('merchant.paymentPlan.unpaidAmount') }}:</span>
          <span class="value text-danger">{{ formatMoney(unpaidAmount) }}</span>
        </div>
        <div class="amount-row" v-if="plan.lateFeeAmount > 0">
          <span class="label">{{ t('merchant.paymentPlan.lateFee') }}:</span>
          <span class="value text-warning">{{ formatMoney(plan.lateFeeAmount) }}</span>
        </div>
      </div>

      <el-divider />

      <!-- 收款表单 -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        size="default"
      >
        <el-form-item :label="t('merchant.paymentPlan.inputPayAmount')" prop="paidAmount">
          <el-input-number
            v-model="form.paidAmount"
            :min="0"
            :max="maxPayAmount"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
          <div class="form-hint">
            {{ t('merchant.paymentPlan.unpaidAmount') }}: {{ formatMoney(unpaidAmount) }}
          </div>
        </el-form-item>

        <el-form-item :label="t('merchant.paymentPlan.inputLateFee')">
          <el-input-number
            v-model="form.lateFeeAmount"
            :min="0"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
          <div class="form-hint" v-if="plan.lateFeeAmount > 0">
            {{ t('merchant.paymentPlan.lateFee') }}: {{ formatMoney(plan.lateFeeAmount) }}
          </div>
        </el-form-item>

        <el-form-item :label="t('merchant.paymentPlan.payRemark')">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="2"
            :placeholder="t('merchant.paymentPlan.payRemarkPlaceholder')"
          />
        </el-form-item>
      </el-form>

      <!-- 预收提示 -->
      <el-alert
        v-if="isPrepayment"
        :title="t('merchant.paymentPlan.payAmountExceed')"
        type="warning"
        :closable="false"
        show-icon
        style="margin-top: 12px"
      />
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ t('merchant.paymentPlan.payConfirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  plan: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'success'])

// 弹窗控制
const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

// 表单
const formRef = ref()
const form = ref({
  paidAmount: 0,
  lateFeeAmount: 0,
  remark: ''
})

const submitting = ref(false)

// 计算属性
const unpaidAmount = computed(() => {
  if (!props.plan) return 0
  return Number(props.plan.planAmount || 0) - Number(props.plan.paidAmount || 0)
})

const maxPayAmount = computed(() => {
  // 允许预收，所以不设上限
  return undefined
})

const isOverdue = computed(() => {
  if (!props.plan) return false
  return props.plan.status === 'OVERDUE' ||
    (props.plan.dueDate && new Date(props.plan.dueDate) < new Date() && props.plan.status !== 'PAID')
})

const isPrepayment = computed(() => {
  return form.value.paidAmount > unpaidAmount.value
})

// 验证规则
const rules = computed(() => ({
  paidAmount: [
    { required: true, message: t('common.inputPlaceholder'), trigger: 'blur' },
    { type: 'number', min: 0.01, message: '金额必须大于0', trigger: 'blur' }
  ]
}))

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const res = await paymentPlanApi.registerPayment(
      props.plan.id,
      form.value.paidAmount,
      form.value.lateFeeAmount
    )
    if (res.code === 200) {
      ElMessage.success(t('merchant.paymentPlan.paySuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Register payment failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    submitting.value = false
  }
}

// 关闭
const handleClose = () => {
  formRef.value?.resetFields()
  form.value = {
    paidAmount: 0,
    lateFeeAmount: 0,
    remark: ''
  }
  dialogVisible.value = false
}

// 监听弹窗打开
watch(() => props.visible, (val) => {
  if (val && props.plan) {
    // 初始化表单
    form.value = {
      paidAmount: unpaidAmount.value,
      lateFeeAmount: props.plan.lateFeeAmount || 0,
      remark: ''
    }
  }
})
</script>

<style lang="scss" scoped>
.payment-dialog-content {
  .plan-info {
    .info-row {
      display: flex;
      justify-content: space-between;
      padding: 8px 0;
      border-bottom: 1px dashed #e2e8f0;

      &:last-child {
        border-bottom: none;
      }

      .label {
        color: var(--text-secondary);
        font-size: 13px;
      }

      .value {
        font-weight: 500;
        color: #1e293b;

        &.bill-no {
          font-family: monospace;
          font-size: 12px;
        }
      }
    }
  }

  .amount-info {
    .amount-row {
      display: flex;
      justify-content: space-between;
      padding: 10px 0;

      .label {
        color: var(--text-secondary);
        font-size: 14px;
      }

      .value {
        font-size: 16px;
        font-weight: 600;
        color: #1e293b;

        &.text-success {
          color: #16a34a;
        }

        &.text-danger {
          color: #dc2626;
        }

        &.text-warning {
          color: #d97706;
        }
      }

      &.highlight {
        background: var(--bg-danger-light);
        margin: 0 -16px;
        padding: 10px 16px;
        border-radius: 4px;
      }
    }
  }

  .form-hint {
    font-size: 12px;
    color: var(--text-secondary);
    margin-top: 4px;
  }

  .text-danger {
    color: #dc2626;
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
