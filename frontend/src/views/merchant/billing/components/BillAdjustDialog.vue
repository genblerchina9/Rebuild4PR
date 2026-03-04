<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.billing.adjustTitle')"
    width="500px"
    :close-on-click-modal="false"
    destroy-on-close
  >
    <!-- 账单信息（只读） -->
    <div class="bill-info">
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item :label="t('merchant.billing.billNo')">
          <span class="bill-no">{{ bill?.billNo }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.billing.currentPlanAmount')">
          <span class="amount">{{ formatMoney(bill?.planAmount) }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.billing.paidAmount')">
          <span class="amount text-success">{{ formatMoney(bill?.paidAmount || 0) }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.billing.currentUnpaid')">
          <span class="amount text-primary">{{ formatMoney(unpaidAmount) }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </div>

    <el-divider />

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="100px"
      size="default"
    >
      <el-form-item :label="t('merchant.billing.adjustType')" prop="adjustType">
        <el-radio-group v-model="form.adjustType">
          <el-radio value="INCREASE">{{ t('merchant.billing.adjustIncrease') }}</el-radio>
          <el-radio value="DECREASE">{{ t('merchant.billing.adjustDecrease') }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item :label="t('merchant.billing.adjustAmount')" prop="adjustAmount">
        <el-input-number
          v-model="form.adjustAmount"
          :precision="2"
          :min="0.01"
          :controls="false"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.billing.afterAdjustAmount')">
        <span class="amount" :class="{ 'text-danger': afterAdjustAmount < 0 }">
          {{ formatMoney(afterAdjustAmount) }}
        </span>
      </el-form-item>

      <el-form-item :label="t('merchant.billing.adjustReason')" prop="adjustReason">
        <el-input
          v-model="form.adjustReason"
          type="textarea"
          :rows="2"
          :placeholder="t('merchant.billing.adjustReasonPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <!-- 警告 -->
    <el-alert
      v-if="showWarning"
      :title="t('merchant.billing.adjustWarning')"
      type="warning"
      show-icon
      :closable="false"
      style="margin-bottom: 16px"
    />

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ t('common.confirm') }}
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
  bill: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'success'])

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

const formRef = ref()
const submitting = ref(false)

const form = ref({
  adjustType: 'INCREASE',
  adjustAmount: null,
  adjustReason: ''
})

const rules = computed(() => ({
  adjustType: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ],
  adjustAmount: [
    { required: true, message: t('merchant.billing.adjustAmountMin'), trigger: 'blur' }
  ]
}))

const unpaidAmount = computed(() => {
  if (!props.bill) return 0
  return (props.bill.planAmount || 0) - (props.bill.paidAmount || 0)
})

const afterAdjustAmount = computed(() => {
  if (!props.bill) return 0
  const current = props.bill.planAmount || 0
  const adj = form.value.adjustAmount || 0
  return form.value.adjustType === 'INCREASE' ? current + adj : current - adj
})

const showWarning = computed(() => {
  if (!props.bill) return false
  const paid = props.bill.paidAmount || 0
  return form.value.adjustType === 'DECREASE' && afterAdjustAmount.value < paid
})

watch(() => props.visible, (val) => {
  if (!val) {
    form.value = { adjustType: 'INCREASE', adjustAmount: null, adjustReason: '' }
  }
})

const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const res = await paymentPlanApi.adjustBillAmount(props.bill.id, {
      adjustType: form.value.adjustType,
      adjustAmount: form.value.adjustAmount,
      adjustReason: form.value.adjustReason
    })
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.adjustSuccess'))
      emit('success')
      dialogVisible.value = false
    } else {
      ElMessage.error(res.message || t('merchant.billing.adjustFailed'))
    }
  } catch (error) {
    console.error('Adjust bill failed:', error)
    ElMessage.error(t('merchant.billing.adjustFailed'))
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.bill-info {
  margin-bottom: 8px;
}

.bill-no {
  font-family: monospace;
}

.amount {
  font-weight: 500;
}

.text-success {
  color: #16a34a;
}

.text-primary {
  color: #2563eb;
}

.text-danger {
  color: #dc2626;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
