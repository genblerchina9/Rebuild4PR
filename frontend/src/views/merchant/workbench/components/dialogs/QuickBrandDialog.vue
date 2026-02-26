<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.quickBrandTitle')"
    width="600px"
    append-to-body
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="100px"
    >
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.brandName')" prop="brandName">
            <el-input v-model="formData.brandName" :placeholder="t('common.inputPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.brandCode')" prop="brandCode">
            <el-input v-model="formData.brandCode" :placeholder="t('common.inputPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.brandLevel')" prop="brandLevel">
            <el-select v-model="formData.brandLevel" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.dialogs.levelInternational')" value="INTERNATIONAL" />
              <el-option :label="t('merchant.dialogs.levelNational')" value="NATIONAL" />
              <el-option :label="t('merchant.dialogs.levelOrdinary')" value="ORDINARY" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.brandType')" prop="brandType">
            <el-select v-model="formData.brandType" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.dialogs.brandTypeAnchor')" value="ANCHOR" />
              <el-option :label="t('merchant.dialogs.brandTypeSubAnchor')" value="SUB_ANCHOR" />
              <el-option :label="t('merchant.dialogs.brandTypeStandard')" value="STANDARD" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.contactPersonLabel')">
            <el-input v-model="formData.contactPerson" :placeholder="t('merchant.dialogs.contactPersonPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.contactPhoneLabel')">
            <el-input v-model="formData.contactPhone" :placeholder="t('merchant.dialogs.contactPhonePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item :label="t('common.remark')">
            <el-input
              v-model="formData.remark"
              type="textarea"
              :rows="2"
              :placeholder="t('common.remarkPlaceholder')"
            />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { createBrand } from '@/api/merchant/brand'
import { ElMessage } from 'element-plus'

const { t } = useI18n()

const props = defineProps({
  modelValue: Boolean
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref()
const submitting = ref(false)

const formData = ref({
  brandName: '',
  brandCode: '',
  brandLevel: null,
  brandType: null,
  contactPerson: '',
  contactPhone: '',
  remark: ''
})

const rules = {
  brandName: [{ required: true, message: () => t('merchant.brand.brandNameRequired'), trigger: 'blur' }],
  brandCode: [{ required: true, message: () => t('merchant.brand.brandCodeRequired'), trigger: 'blur' }],
  brandLevel: [{ required: true, message: () => t('merchant.brand.brandLevelRequired'), trigger: 'change' }]
}

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    const res = await createBrand(formData.value)
    ElMessage.success(t('merchant.dialogs.brandCreated'))
    emit('success', res.data)
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('merchant.dialogs.brandCreateFailed'))
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    brandName: '',
    brandCode: '',
    brandLevel: null,
    brandType: null,
    contactPerson: '',
    contactPhone: '',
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
