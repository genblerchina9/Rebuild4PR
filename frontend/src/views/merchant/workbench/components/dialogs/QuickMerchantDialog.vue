<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.quickMerchantTitle')"
    width="700px"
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
          <el-form-item :label="t('merchant.dialogs.merchantNameLabel')" prop="merchantName">
            <el-input v-model="formData.merchantName" :placeholder="t('merchant.dialogs.merchantNamePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.merchantCodeLabel')" prop="merchantCode">
            <el-input v-model="formData.merchantCode" :placeholder="t('merchant.dialogs.merchantCodePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.merchantLevelLabel')" prop="merchantLevel">
            <el-select v-model="formData.merchantLevel" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.dialogs.levelInternational')" value="INTERNATIONAL" />
              <el-option :label="t('merchant.dialogs.levelNational')" value="NATIONAL" />
              <el-option :label="t('merchant.dialogs.levelOrdinary')" value="ORDINARY" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.industryLabel')" prop="industryId">
            <el-select v-model="formData.industryId" :placeholder="t('common.selectPlaceholder')" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in industryOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.contactPersonLabel')">
            <el-input v-model="formData.contactPerson" :placeholder="t('merchant.dialogs.contactPersonPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.contactPhoneLabel')" prop="contactPhone">
            <el-input v-model="formData.contactPhone" :placeholder="t('merchant.dialogs.contactPhonePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.contactEmailLabel')" prop="contactEmail">
            <el-input v-model="formData.contactEmail" :placeholder="t('merchant.dialogs.contactEmailPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.foundingYearLabel')">
            <el-input-number
              v-model="formData.foundingYear"
              :min="1900"
              :max="2100"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item :label="t('merchant.dialogs.headquartersLabel')">
            <el-input v-model="formData.headquarters" :placeholder="t('merchant.dialogs.headquartersPlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item :label="t('merchant.dialogs.merchantDescLabel')">
            <el-input
              v-model="formData.merchantDescription"
              type="textarea"
              :rows="2"
              :placeholder="t('merchant.dialogs.merchantDescPlaceholder')"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.dialogs.websiteLabel')">
            <el-input v-model="formData.website" :placeholder="t('merchant.dialogs.websitePlaceholder')" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item :label="t('merchant.dialogs.preferredLabel')">
            <el-switch v-model="formData.isPreferred" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item :label="t('merchant.dialogs.alternativeLabel')">
            <el-switch v-model="formData.isAlternative" :active-value="1" :inactive-value="0" />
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
import { createMerchant } from '@/api/merchant/info'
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

const industryOptions = computed(() => [
  { id: 1, name: t('merchant.dialogs.industryCatering') },
  { id: 2, name: t('merchant.dialogs.industryRetail') },
  { id: 3, name: t('merchant.dialogs.industryEntertainment') },
  { id: 4, name: t('merchant.dialogs.industryService') },
  { id: 5, name: t('merchant.dialogs.industryChildren') },
  { id: 6, name: t('merchant.dialogs.industryOther') }
])

const formData = ref({
  merchantName: '',
  merchantCode: '',
  merchantLevel: null,
  industryId: null,
  contactPerson: '',
  contactPhone: '',
  contactEmail: '',
  foundingYear: null,
  headquarters: '',
  merchantDescription: '',
  website: '',
  isPreferred: 0,
  isAlternative: 0,
  remark: ''
})

const rules = {
  merchantName: [{ required: true, message: () => t('merchant.dialogs.merchantNameRequired'), trigger: 'blur' }],
  merchantCode: [{ required: true, message: () => t('merchant.dialogs.merchantCodeRequired'), trigger: 'blur' }],
  merchantLevel: [{ required: true, message: () => t('merchant.dialogs.merchantLevelRequired'), trigger: 'change' }],
  industryId: [{ required: true, message: () => t('merchant.dialogs.industryRequired'), trigger: 'change' }],
  contactPhone: [{ pattern: /^1[3-9]\d{9}$/, message: () => t('merchant.dialogs.phoneFormatError'), trigger: 'blur' }],
  contactEmail: [{ type: 'email', message: () => t('merchant.dialogs.emailFormatError'), trigger: 'blur' }]
}

const handleClose = () => {
  visible.value = false
  resetForm()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    const res = await createMerchant(formData.value)
    ElMessage.success(t('merchant.dialogs.merchantCreated'))
    emit('success', res.data)
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage.error(t('merchant.dialogs.merchantCreateFailed'))
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = {
    merchantName: '',
    merchantCode: '',
    merchantLevel: null,
    industryId: null,
    contactPerson: '',
    contactPhone: '',
    contactEmail: '',
    foundingYear: null,
    headquarters: '',
    merchantDescription: '',
    website: '',
    isPreferred: 0,
    isAlternative: 0,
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
