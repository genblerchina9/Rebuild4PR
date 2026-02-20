<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.exitTitle')"
    width="500px"
    append-to-body
    @close="handleClose"
  >
    <el-alert
      type="warning"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
    >
      <template #title>
        {{ hasWorkflow ? t('merchant.dialogs.exitAlertApproval') : t('merchant.dialogs.exitAlertDirect') }}
      </template>
    </el-alert>

    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item :label="t('merchant.dialogs.shopLabel')">
        <span>{{ assetDetail?.name || assetDetail?.code || '-' }}</span>
      </el-form-item>

      <el-form-item :label="t('merchant.dialogs.exitDate')" prop="exitDate">
        <el-date-picker
          v-model="formData.exitDate"
          type="date"
          :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.dialogs.exitReason')" prop="exitReason">
        <el-select v-model="formData.exitReason" :placeholder="t('common.selectPlaceholder')" style="width: 100%">
          <el-option :label="t('merchant.dialogs.exitReasonExpired')" value="CONTRACT_EXPIRED" />
          <el-option :label="t('merchant.dialogs.exitReasonEarlyTermination')" value="EARLY_TERMINATION" />
          <el-option :label="t('merchant.dialogs.exitReasonBreach')" value="BREACH" />
          <el-option :label="t('merchant.dialogs.exitReasonNegotiated')" value="NEGOTIATED" />
          <el-option :label="t('merchant.dialogs.exitReasonOther')" value="OTHER" />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('common.remark')">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('common.remarkPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="danger" :loading="submitting" @click="handleSubmit">
        {{ hasWorkflow ? t('merchant.dialogs.submitApproval') : t('merchant.dialogs.confirmExit') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { merchantExit } from '@/api/merchant/workbench'
import { submitWithWorkflow } from '@/utils/workflowIntegration'
import { ElMessage } from 'element-plus'

const { t } = useI18n()

const props = defineProps({
  modelValue: Boolean,
  assetDetail: Object
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)
const hasWorkflow = ref(false)

const formData = ref({
  exitDate: new Date(),
  exitReason: '',
  remark: ''
})

const rules = {
  exitDate: [{ required: true, message: () => t('merchant.dialogs.exitDateRequired'), trigger: 'change' }],
  exitReason: [{ required: true, message: () => t('merchant.dialogs.exitReasonRequired'), trigger: 'change' }]
}

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  if (!props.assetDetail?.id) return

  try {
    await formRef.value.validate()
    submitting.value = true

    const result = await submitWithWorkflow({
      businessType: 'MERCHANT_EXIT',
      businessId: props.assetDetail.id,
      businessTitle: `商户退场-${props.assetDetail.name || props.assetDetail.code}`,
      directAction: async () => {
        await merchantExit({
          assetId: props.assetDetail.id,
          exitDate: formData.value.exitDate,
          exitReason: formData.value.exitReason,
          remark: formData.value.remark
        })
      },
      variables: {
        assetName: props.assetDetail.name,
        exitReason: formData.value.exitReason
      }
    })

    if (result.needApproval) {
      ElMessage.success(t('merchant.dialogs.exitApprovalSubmitted'))
    } else {
      ElMessage.success(t('merchant.dialogs.exitSuccess'))
    }
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(error.message || t('merchant.dialogs.exitFailed'))
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = { exitDate: new Date(), exitReason: '', remark: '' }
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
  }
})
</script>
