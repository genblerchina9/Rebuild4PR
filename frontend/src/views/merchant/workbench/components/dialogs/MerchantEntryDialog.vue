<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.entryTitle')"
    width="500px"
    append-to-body
    @close="handleClose"
  >
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
    >
      <template #title>
        {{ hasWorkflow ? t('merchant.dialogs.entryAlertApproval') : t('merchant.dialogs.entryAlertDirect') }}
      </template>
    </el-alert>

    <el-form
      ref="formRef"
      :model="formData"
      label-width="100px"
    >
      <el-form-item :label="t('merchant.dialogs.shopLabel')">
        <span>{{ assetDetail?.name || assetDetail?.code || '-' }}</span>
      </el-form-item>

      <el-form-item :label="t('merchant.dialogs.entryDate')">
        <el-date-picker
          v-model="formData.entryDate"
          type="date"
          :placeholder="t('merchant.dialogs.selectDatePlaceholder')"
          style="width: 100%"
        />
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
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ hasWorkflow ? t('merchant.dialogs.submitApproval') : t('merchant.dialogs.confirmEntry') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { merchantEntry } from '@/api/merchant/workbench'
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
  entryDate: new Date(),
  remark: ''
})

const handleClose = () => {
  visible.value = false
  formData.value = { entryDate: new Date(), remark: '' }
}

const handleSubmit = async () => {
  if (!props.assetDetail?.id) return

  try {
    submitting.value = true

    const result = await submitWithWorkflow({
      businessType: 'MERCHANT_ENTRY',
      businessId: props.assetDetail.id,
      businessTitle: `商户进场-${props.assetDetail.name || props.assetDetail.code}`,
      directAction: async () => {
        await merchantEntry({
          assetId: props.assetDetail.id,
          entryDate: formData.value.entryDate,
          remark: formData.value.remark
        })
      },
      variables: {
        assetName: props.assetDetail.name,
        merchantName: props.assetDetail.merchantName
      }
    })

    if (result.needApproval) {
      ElMessage.success(t('merchant.dialogs.entryApprovalSubmitted'))
    } else {
      ElMessage.success(t('merchant.dialogs.entrySuccess'))
    }
    emit('success')
    handleClose()
  } catch (error) {
    ElMessage.error(error.message || t('merchant.dialogs.entryFailed'))
  } finally {
    submitting.value = false
  }
}

watch(visible, (val) => {
  if (val) {
    formData.value = { entryDate: new Date(), remark: '' }
  }
})
</script>
