<template>
  <el-dialog
    v-model="visible"
    title="意向签约转化"
    width="500px"
    @close="handleClose"
  >
    <el-alert
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
    >
      <template #title>
        将意向转化为合同。{{ hasWorkflow ? '本操作需要审批，提交后将进入审批流程。' : '确认后将直接执行转化。' }}
      </template>
    </el-alert>

    <el-descriptions :column="1" size="small" border>
      <el-descriptions-item label="铺位">
        {{ assetDetail?.name || assetDetail?.code || '-' }}
      </el-descriptions-item>
      <el-descriptions-item label="商户">
        {{ assetDetail?.merchantName || '-' }}
      </el-descriptions-item>
      <el-descriptions-item label="品牌">
        {{ assetDetail?.brandName || '-' }}
      </el-descriptions-item>
      <el-descriptions-item label="拟议租金">
        {{ assetDetail?.proposedRent ? `${assetDetail.proposedRent} 元/㎡/月` : '-' }}
      </el-descriptions-item>
    </el-descriptions>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ hasWorkflow ? '提交审批' : '确认转化' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { convertToContract } from '@/api/merchant/intention'
import { submitWithWorkflow } from '@/utils/workflowIntegration'
import { ElMessage } from 'element-plus'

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
    ElMessage.warning('无有效意向')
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
      ElMessage.success('已提交审批，请等待审批结果')
    } else {
      ElMessage.success('签约转化成功')
    }
    emit('success')
    handleClose()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    submitting.value = false
  }
}
</script>
