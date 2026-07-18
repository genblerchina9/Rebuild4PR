<template>
  <el-dialog v-model="visible" title="终止采购合同" width="480px" :close-on-click-modal="false" :teleported="false" @close="handleClose">
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="80px">
      <el-form-item label="合同编号">
        <span>{{ contractData?.contractNo }}</span>
      </el-form-item>
      <el-form-item label="终止原因" prop="terminationReason">
        <el-input v-model="formData.terminationReason" type="textarea" :rows="3" placeholder="请输入终止原因" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="danger" :loading="submitting" @click="handleSubmit">确认终止</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { terminatePurchaseContract } from '@/api/self/index'

const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const formRef = ref()
const contractData = ref(null)

const formData = reactive({ terminationReason: '' })
const rules = {
  terminationReason: [{ required: true, message: '请输入终止原因', trigger: 'blur' }]
}

const open = (contract) => {
  contractData.value = contract
  formData.terminationReason = ''
  visible.value = true
}

const handleClose = () => {
  visible.value = false
  formRef.value?.resetFields()
}

const handleSubmit = async () => {
  try { await formRef.value?.validate() } catch { return }
  submitting.value = true
  try {
    const res = await terminatePurchaseContract(contractData.value.id, formData)
    if (res.code === 200) {
      ElMessage.success('合同已终止')
      visible.value = false
      emit('success')
    } else {
      ElMessage.error(res.msg || res.message || '终止失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '终止失败')
  } finally {
    submitting.value = false
  }
}

defineExpose({ open })
</script>
