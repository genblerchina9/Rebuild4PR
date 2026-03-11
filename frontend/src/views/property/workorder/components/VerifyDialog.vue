<template>
  <el-dialog :title="t('property.workorder.verifyTitle')" v-model="visible" width="480px" append-to-body destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item :label="t('property.workorder.verifyResult')" prop="passed">
        <el-radio-group v-model="form.passed">
          <el-radio :value="true">{{ t('property.workorder.verifyPassed') }}</el-radio>
          <el-radio :value="false">{{ t('property.workorder.verifyRejected') }}</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item :label="t('property.workorder.verifyRating')">
        <el-rate v-model="form.rating" :max="5" allow-half show-score />
      </el-form-item>
      <el-form-item :label="t('property.workorder.verifyComment')" prop="comment">
        <el-input v-model="form.comment" type="textarea" :rows="3" :placeholder="t('property.workorder.verifyCommentPlaceholder')" maxlength="300" />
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
import { verifyOrder } from '@/api/property/workorder'

const { t } = useI18n()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const orderId = ref(null)
const formRef = ref()

const form = ref({
  passed: true,
  rating: 5,
  comment: '',
})

const rules = computed(() => ({
  passed: [{ required: true, message: t('property.workorder.verifyResultRequired'), trigger: 'change' }],
}))

function open(id) {
  orderId.value = id
  form.value = { passed: true, rating: 5, comment: '' }
  visible.value = true
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
  } catch { return }

  submitting.value = true
  try {
    await verifyOrder(orderId.value, {
      result: form.value.passed ? 'PASSED' : 'FAILED',
      remark: form.value.comment,
    })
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
