<template>
  <el-dialog
    v-model="visible"
    title="商户进场"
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
        确认商户进场。{{ hasWorkflow ? '本操作需要审批，提交后将进入审批流程。' : '确认后铺位状态将变为已出租。' }}
      </template>
    </el-alert>

    <el-form
      ref="formRef"
      :model="formData"
      label-width="100px"
    >
      <el-form-item label="铺位">
        <span>{{ assetDetail?.name || assetDetail?.code || '-' }}</span>
      </el-form-item>

      <el-form-item label="进场日期">
        <el-date-picker
          v-model="formData.entryDate"
          type="date"
          placeholder="选择日期"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="备注">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          placeholder="请输入备注"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ hasWorkflow ? '提交审批' : '确认进场' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { merchantEntry } from '@/api/merchant/workbench'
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
      ElMessage.success('已提交审批，请等待审批结果')
    } else {
      ElMessage.success('商户进场成功')
    }
    emit('success')
    handleClose()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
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
