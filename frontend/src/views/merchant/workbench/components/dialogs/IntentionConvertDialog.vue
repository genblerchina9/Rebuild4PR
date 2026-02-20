<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.convertTitle')"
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
        {{ hasWorkflow ? t('merchant.dialogs.convertAlertApproval') : t('merchant.dialogs.convertAlertDirect') }}
      </template>
    </el-alert>

    <el-descriptions :column="1" size="small" border>
      <el-descriptions-item :label="t('merchant.dialogs.shopLabel')">
        {{ assetDetail?.name || assetDetail?.code || '-' }}
      </el-descriptions-item>
      <el-descriptions-item :label="t('merchant.dialogs.merchantLabel')">
        {{ assetDetail?.merchantName || '-' }}
      </el-descriptions-item>
      <el-descriptions-item :label="t('merchant.dialogs.brandLabel')">
        {{ assetDetail?.brandName || '-' }}
      </el-descriptions-item>
      <el-descriptions-item :label="t('merchant.dialogs.proposedRent')">
        {{ assetDetail?.proposedRent ? `${assetDetail.proposedRent} ${t('merchant.policy.unitYuanPerSqmMonth')}` : '-' }}
      </el-descriptions-item>
    </el-descriptions>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ hasWorkflow ? t('merchant.dialogs.submitApproval') : t('merchant.dialogs.confirmConvert') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { convertToContract } from '@/api/merchant/intention'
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

const submitting = ref(false)
const hasWorkflow = ref(false)

const handleClose = () => {
  visible.value = false
}

const handleSubmit = async () => {
  if (!props.assetDetail?.intentionId) {
    ElMessage.warning(t('merchant.dialogs.noValidIntentionForConvert'))
    return
  }

  try {
    submitting.value = true

    const result = await submitWithWorkflow({
      businessType: 'INTENTION_CONVERT',
      businessId: props.assetDetail.intentionId,
      businessTitle: `意向签约转化-${props.assetDetail.name || props.assetDetail.code}`,
      directAction: async () => {
        await convertToContract(props.assetDetail.intentionId, null)
      },
      variables: {
        assetId: props.assetDetail.id,
        merchantName: props.assetDetail.merchantName
      }
    })

    if (result.needApproval) {
      ElMessage.success(t('merchant.dialogs.convertApprovalSubmitted'))
    } else {
      ElMessage.success(t('merchant.dialogs.convertSuccess'))
    }
    emit('success')
    handleClose()
  } catch (error) {
    ElMessage.error(error.message || t('merchant.dialogs.convertFailed'))
  } finally {
    submitting.value = false
  }
}
</script>
