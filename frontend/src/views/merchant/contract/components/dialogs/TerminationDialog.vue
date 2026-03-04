<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.termination.createTitle')"
    width="640px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="100px">
      <el-form-item :label="t('merchant.termination.contractNo')">
        <span>{{ contractData?.contractNo }}</span>
      </el-form-item>
      <el-form-item :label="t('merchant.termination.merchantName')">
        <span>{{ contractData?.merchantName }}</span>
      </el-form-item>
      <el-form-item :label="t('merchant.termination.assetName')">
        <span>{{ contractData?.assetName }}</span>
      </el-form-item>
      <el-form-item :label="t('merchant.termination.contractEnd')">
        <span>{{ contractData?.contractEnd }}</span>
      </el-form-item>

      <el-divider />

      <el-form-item :label="t('merchant.termination.type')" prop="terminationType">
        <el-radio-group v-model="formData.terminationType">
          <el-radio label="NORMAL_EXPIRY">{{ t('merchant.termination.normalExpiry') }}</el-radio>
          <el-radio label="EARLY_TERMINATION">{{ t('merchant.termination.earlyTermination') }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item :label="t('merchant.termination.exitReason')" prop="exitReason">
        <el-select v-model="formData.exitReason" :teleported="false" clearable style="width: 100%">
          <el-option label="合同到期" value="CONTRACT_EXPIRED" />
          <el-option label="违约" value="BREACH" />
          <el-option label="协商解除" value="NEGOTIATED" />
          <el-option label="其他" value="OTHER" />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('merchant.termination.exitDate')" prop="exitDate">
        <el-date-picker
          v-model="formData.exitDate"
          type="date"
          value-format="YYYY-MM-DD"
          :teleported="false"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item
        v-if="formData.terminationType === 'EARLY_TERMINATION'"
        :label="t('merchant.termination.penaltyAmount')"
        prop="penaltyAmount"
      >
        <el-input-number
          v-model="formData.penaltyAmount"
          :min="0"
          :precision="2"
          :step="100"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.termination.remark')">
        <el-input v-model="formData.remark" type="textarea" :rows="3" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('merchant.termination.createAndCalc') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { createTermination } from '@/api/merchant/contractTermination'

const { t } = useI18n()
const emit = defineEmits(['success'])

const visible = ref(false)
const submitting = ref(false)
const formRef = ref()
const contractData = ref(null)

const formData = reactive({
  contractId: null,
  terminationType: 'NORMAL_EXPIRY',
  exitReason: null,
  exitDate: null,
  penaltyAmount: 0,
  remark: ''
})

const rules = {
  terminationType: [{ required: true, message: '请选择退场类型', trigger: 'change' }],
  exitDate: [{ required: true, message: '请选择退场日期', trigger: 'change' }]
}

const open = (contract) => {
  contractData.value = contract
  formData.contractId = contract.id
  formData.terminationType = 'NORMAL_EXPIRY'
  formData.exitReason = null
  formData.exitDate = contract.contractEnd || null
  formData.penaltyAmount = 0
  formData.remark = ''
  visible.value = true
}

const handleClose = () => {
  visible.value = false
  formRef.value?.resetFields()
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const res = await createTermination(formData)
    if (res.code === 200) {
      ElMessage.success('退场申请已创建')
      visible.value = false
      emit('success', res.data)
    } else {
      ElMessage.error(res.msg || '创建失败')
    }
  } catch (e) {
    ElMessage.error(e.message || '创建失败')
  } finally {
    submitting.value = false
  }
}

defineExpose({ open })
</script>
