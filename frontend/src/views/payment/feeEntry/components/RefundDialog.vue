<template>
  <el-dialog
    :title="t('merchant.feeEntry.refundFee')"
    :model-value="visible"
    width="500px"
    @update:model-value="$emit('update:visible', $event)"
    @close="handleClose"
    destroy-on-close
  >
    <div v-if="feeData" class="refund-info">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item :label="t('merchant.feeEntry.contractNo')">
          {{ feeData.contractNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.feeEntry.feeItemName')">
          {{ feeData.feeItemName }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.feeEntry.amount')">
          {{ formatMoney(feeData.actualAmount) }}
        </el-descriptions-item>
      </el-descriptions>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        style="margin-top: 20px"
      >
        <el-form-item :label="t('merchant.feeEntry.refundAmount')" prop="refundAmount">
          <el-input-number
            v-model="form.refundAmount"
            :precision="2"
            :min="0.01"
            :max="maxRefundAmount"
            :step="100"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.feeEntry.refundRemark')">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            :placeholder="t('common.inputPlaceholder')"
          />
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { refundFee } from '@/api/merchant/contractMonthlyFee'

const props = defineProps({
  visible: { type: Boolean, default: false },
  feeData: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'success'])

const { t } = useI18n()

const formRef = ref()
const submitting = ref(false)

const maxRefundAmount = computed(() => {
  return props.feeData ? Number(props.feeData.actualAmount) || 0 : 0
})

const form = reactive({
  refundAmount: 0,
  remark: ''
})

const rules = computed(() => ({
  refundAmount: [{ required: true, message: t('common.inputPlaceholder'), trigger: 'blur' }]
}))

const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  try {
    await ElMessageBox.confirm(
      t('merchant.feeEntry.refundConfirm'),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  submitting.value = true
  try {
    const res = await refundFee(props.feeData.id, {
      refundAmount: form.refundAmount,
      remark: form.remark
    })
    if (res.code === 200) {
      ElMessage.success(t('merchant.feeEntry.refundSuccess'))
      emit('update:visible', false)
      emit('success')
    } else {
      ElMessage.error(res.message || t('merchant.feeEntry.refundFailed'))
    }
  } catch (error) {
    console.error('Refund failed:', error)
    ElMessage.error(t('merchant.feeEntry.refundFailed'))
  } finally {
    submitting.value = false
  }
}

const handleClose = () => {
  form.refundAmount = 0
  form.remark = ''
}

watch(() => props.visible, (val) => {
  if (val && props.feeData) {
    form.refundAmount = Number(props.feeData.actualAmount) || 0
    form.remark = ''
  }
})
</script>

<style scoped>
.refund-info {
  padding: 0 8px;
}
</style>
