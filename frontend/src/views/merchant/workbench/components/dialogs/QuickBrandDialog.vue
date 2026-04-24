<template>
  <el-dialog
    v-model="visible"
    :title="t('merchant.dialogs.quickBrandTitle')"
    width="750px"
    append-to-body
    destroy-on-close
    top="5vh"
    :close-on-click-modal="false"
    class="brand-form-dialog"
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
            <el-input v-model="formData.brandName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.brandName')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.brandCode')">
            <el-input disabled :placeholder="t('merchant.brand.autoGenerate') || t('merchant.info.autoGenerateCode')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.brandLevel')" prop="brandLevel">
            <el-select v-model="formData.brandLevel" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.brand.brandLevel')" style="width: 100%" :teleported="false">
              <el-option
                v-for="dict in brandLevelOptions"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.industry')" prop="industryId">
            <el-select v-model="formData.industryId" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
              <el-option
                v-for="item in industryOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.contactPerson')" prop="contactPerson">
            <el-input v-model="formData.contactPerson" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.contactPerson')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.contactPhone')" prop="contactPhone">
            <el-input v-model="formData.contactPhone" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.contactPhone')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.contactEmail')" prop="contactEmail">
            <el-input v-model="formData.contactEmail" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.contactEmail')" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.foundingYear')" prop="foundingYear">
            <el-input-number v-model="formData.foundingYear" :min="1900" :max="2100" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="24">
          <el-form-item :label="t('merchant.brand.headquarters')" prop="headquarters">
            <el-input v-model="formData.headquarters" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.headquarters')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="24">
          <el-form-item :label="t('merchant.brand.brandDescription')" prop="brandDescription">
            <el-input v-model="formData.brandDescription" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.brandDescription')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="24">
          <el-form-item :label="t('merchant.brand.website')" prop="website">
            <el-input v-model="formData.website" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.website')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="24">
          <el-form-item :label="t('merchant.brand.cooperationCases')" prop="cooperationCases">
            <el-input v-model="formData.cooperationCases" type="textarea" :rows="2" :placeholder="t('merchant.brand.cooperationCasesPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <!-- 经营条件 -->
      <el-divider content-position="left">{{ t('merchant.brand.businessConditions') }}</el-divider>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.brandType')" prop="brandType">
            <el-select v-model="formData.brandType" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.brand.brandType')" style="width: 100%" :teleported="false">
              <el-option :label="t('merchant.brand.typeAnchor')" value="ANCHOR" />
              <el-option :label="t('merchant.brand.typeSubAnchor')" value="SUB_ANCHOR" />
              <el-option :label="t('merchant.brand.typeStandard')" value="STANDARD" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.rentTolerance')" prop="rentTolerance">
            <el-input-number v-model="formData.rentTolerance" :min="0" :precision="2" :controls="false" :placeholder="t('merchant.brand.rentToleranceUnit')" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.minArea')" prop="minArea">
            <el-input-number v-model="formData.minArea" :min="0" :precision="2" :controls="false" :placeholder="t('common.squareMeter')" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.maxArea')" prop="maxArea">
            <el-input-number v-model="formData.maxArea" :min="0" :precision="2" :controls="false" :placeholder="t('common.squareMeter')" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.needExhaust')" prop="needExhaust">
            <el-switch v-model="formData.needExhaust" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.needPower')" prop="needPower">
            <el-switch v-model="formData.needPower" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="24">
          <el-form-item :label="t('merchant.brand.powerDemand')" prop="powerDemand">
            <el-input v-model="formData.powerDemand" :placeholder="t('merchant.brand.powerDemandPlaceholder')" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-divider content-position="left">{{ t('merchant.brand.statusAndSettings') }}</el-divider>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.preferredBrand')" prop="isPreferred">
            <el-switch v-model="formData.isPreferred" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.alternativeBrand')" prop="isAlternative">
            <el-switch v-model="formData.isAlternative" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.brand.sortOrder')" prop="sortOrder">
            <el-input-number v-model="formData.sortOrder" :min="0" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="16">
        <el-col :span="24">
          <el-form-item :label="t('common.remark')" prop="remark">
            <el-input v-model="formData.remark" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('common.remark')" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button type="primary" :loading="submitting" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      </div>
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

const brandLevelOptions = computed(() => [
  { label: t('merchant.brand.levelInternational'), value: 'INTERNATIONAL' },
  { label: t('merchant.brand.levelNational'), value: 'NATIONAL' },
  { label: t('merchant.brand.levelOrdinary'), value: 'ORDINARY' }
])

const industryOptions = computed(() => [
  { id: '1', name: t('merchant.industry.food') },
  { id: '2', name: t('merchant.industry.retail') },
  { id: '3', name: t('merchant.industry.entertainment') },
  { id: '4', name: t('merchant.industry.service') },
  { id: '5', name: t('merchant.industry.children') },
  { id: '6', name: t('merchant.industry.other') }
])

const initForm = () => ({
  brandName: '',
  brandLevel: null,
  industryId: null,
  contactPerson: '',
  contactPhone: '',
  contactEmail: '',
  foundingYear: null,
  headquarters: '',
  brandDescription: '',
  website: '',
  cooperationCases: '',
  brandType: null,
  rentTolerance: null,
  minArea: null,
  maxArea: null,
  needExhaust: 0,
  needPower: 0,
  powerDemand: '',
  isPreferred: 0,
  isAlternative: 0,
  sortOrder: 0,
  remark: ''
})

const formData = ref(initForm())

const rules = {
  brandName: [{ required: true, message: () => t('merchant.brand.brandNameRequired'), trigger: 'blur' }],
  brandLevel: [{ required: true, message: () => t('merchant.brand.brandLevelRequired'), trigger: 'change' }],
  industryId: [{ required: true, message: () => t('merchant.brand.industryRequired'), trigger: 'change' }],
  contactPhone: [{ pattern: /^1[3-9]\d{9}$/, message: () => t('merchant.brand.phoneInvalid'), trigger: 'blur' }],
  contactEmail: [{ type: 'email', message: () => t('merchant.brand.emailInvalid'), trigger: 'blur' }]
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
    ElMessage({ type: 'success', message: t('merchant.dialogs.brandCreated'), zIndex: 10000 })
    emit('success', res.data)
    handleClose()
  } catch (error) {
    if (error !== false) {
      ElMessage({ type: 'error', message: t('merchant.dialogs.brandCreateFailed'), zIndex: 10000 })
    }
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formData.value = initForm()
  formRef.value?.clearValidate()
}

watch(visible, (val) => {
  if (val) {
    resetForm()
  }
})
</script>

<style lang="scss">
.brand-form-dialog .el-dialog__body {
  max-height: calc(90vh - 120px);
  overflow-y: auto;
}
</style>
