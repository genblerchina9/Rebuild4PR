<template>
  <el-dialog :title="mode === 'complete' ? t('property.workorder.completeTitle') : t('property.workorder.processTitle')" v-model="visible" width="520px" append-to-body destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item :label="mode === 'complete' ? t('property.workorder.completeContent') : t('property.workorder.processContent')" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="4"
          :placeholder="mode === 'complete' ? t('property.workorder.completeContentPlaceholder') : t('property.workorder.processContentPlaceholder')"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
      <el-form-item v-if="mode === 'complete'" :label="t('property.workorder.completeCost')">
        <el-input-number v-model="form.repairCost" :precision="2" :min="0" :max="9999999" style="width: 200px" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { addProcessLog, completeOrder } from '@/api/property/workorder'

const { t } = useI18n()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const orderId = ref(null)
const mode = ref('log')
const formRef = ref()

const form = ref({
  content: '',
  repairCost: null,
})

const rules = computed(() => ({
  content: [{ required: true, message: t('property.workorder.processContentRequired'), trigger: 'blur' }],
}))

function open(id, dialogMode) {
  orderId.value = id
  mode.value = dialogMode || 'log'
  form.value = { content: '', repairCost: null }
  visible.value = true
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
  } catch { return }

  submitting.value = true
  try {
    const data = { content: form.value.content }
    if (mode.value === 'complete') {
      data.repairCost = form.value.repairCost
      await completeOrder(orderId.value, data)
    } else {
      await addProcessLog(orderId.value, data)
    }
    ElMessage.success(t('common.operationSuccess'))
    visible.value = false
    emit('success')
  } catch (e) {
    ElMessage.error(e.message || t('common.operationFailed'))
  } finally {
    submitting.value = false
  }
}

defineExpose({ open })
</script>
