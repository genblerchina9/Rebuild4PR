<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.quickIntention.title')"
    width="600px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-form-item :label="t('merchant.quickIntention.merchant')" prop="merchantId">
        <el-select
          v-model="formData.merchantId"
          :placeholder="t('merchant.quickIntention.selectMerchant')"
          filterable
          style="width: 100%"
        >
          <el-option
            v-for="merchant in merchantOptions"
            :key="merchant.id"
            :label="merchant.name"
            :value="merchant.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('merchant.quickIntention.proposedRent')" prop="proposedRent">
        <el-input-number
          v-model="formData.proposedRent"
          :min="0"
          :precision="2"
          controls-position="right"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.quickIntention.intentionDate')">
        <el-date-picker
          v-model="formData.intentionDate"
          type="date"
          :placeholder="t('merchant.quickIntention.selectDate')"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.quickIntention.remark')">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('merchant.quickIntention.remarkPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('merchant.quickIntention.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('merchant.quickIntention.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { quickCreateIntention } from '@/api/merchant/workbench'
import { ElMessage } from 'element-plus'

const { t } = useI18n()

const props = defineProps({
  modelValue: Boolean,
  assetId: Number
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)

const formData = ref({
  merchantId: null,
  proposedRent: null,
  intentionDate: new Date(),
  remark: ''
})

const rules = {
  merchantId: [{ required: true, message: () => t('merchant.quickIntention.merchantRequired'), trigger: 'change' }],
  proposedRent: [{ required: true, message: () => t('merchant.quickIntention.proposedRentRequired'), trigger: 'blur' }]
}

// 商户选项（模拟数据）
const merchantOptions = ref([
  { id: 1, name: '测试商户A' },
  { id: 2, name: '测试商户B' }
])

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitting.value = true

    const data = {
      assetId: props.assetId,
      ...formData.value
    }

    await quickCreateIntention(data)

    ElMessage.success(t('merchant.quickIntention.createSuccess'))
    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('merchant.quickIntention.createFailed'))
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    merchantId: null,
    proposedRent: null,
    intentionDate: new Date(),
    remark: ''
  }
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
  }
})
</script>
