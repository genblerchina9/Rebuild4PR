<template>
  <el-dialog
    v-model="visible"
    title="商户退场"
    width="500px"
    @close="handleClose"
  >
    <el-alert
      type="warning"
      :closable="false"
      show-icon
      style="margin-bottom: 16px"
    >
      <template #title>
        确认商户退场。{{ hasWorkflow ? '本操作需要审批，提交后将进入审批流程。' : '确认后铺位状态将变为空置，相关意向将被关闭。' }}
      </template>
    </el-alert>

    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item label="铺位">
        <span>{{ assetDetail?.name || assetDetail?.code || '-' }}</span>
      </el-form-item>

      <el-form-item label="退场日期" prop="exitDate">
        <el-date-picker
          v-model="formData.exitDate"
          type="date"
          placeholder="选择日期"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="退场原因" prop="exitReason">
        <el-select v-model="formData.exitReason" placeholder="请选择" style="width: 100%">
          <el-option label="合同到期" value="CONTRACT_EXPIRED" />
          <el-option label="提前退租" value="EARLY_TERMINATION" />
          <el-option label="违约退场" value="BREACH" />
          <el-option label="协商退场" value="NEGOTIATED" />
          <el-option label="其他" value="OTHER" />
        </el-select>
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
      <el-button type="danger" :loading="submitting" @click="handleSubmit">
        {{ hasWorkflow ? '提交审批' : '确认退场' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { merchantExit } from '@/api/merchant/workbench'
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
  exitDate: new Date(),
  exitReason: '',
  remark: ''
})

const rules = {
  exitDate: [{ required: true, message: '请选择退场日期', trigger: 'change' }],
  exitReason: [{ required: true, message: '请选择退场原因', trigger: 'change' }]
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
      ElMessage.success('已提交审批，请等待审批结果')
    } else {
      ElMessage.success('商户退场成功')
    }
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(error.message || '操作失败')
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
