<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
    width="560px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-form-item :label="t('systemMgmt.feeItem.itemCode')" prop="itemCode">
        <el-input
          v-model="formData.itemCode"
          :placeholder="t('systemMgmt.feeItem.itemCodePlaceholder')"
          :disabled="mode === 'edit'"
          maxlength="50"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.itemName')" prop="itemName">
        <el-input
          v-model="formData.itemName"
          :placeholder="t('systemMgmt.feeItem.itemNamePlaceholder')"
          maxlength="100"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.category')" prop="category">
        <el-select
          v-model="formData.category"
          :placeholder="t('systemMgmt.feeItem.categoryPlaceholder')"
          style="width: 100%"
          :teleported="false"
        >
          <el-option
            v-for="item in categoryOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.calcType')" prop="calcType">
        <el-select
          v-model="formData.calcType"
          :placeholder="t('systemMgmt.feeItem.calcTypePlaceholder')"
          style="width: 100%"
          :teleported="false"
        >
          <el-option
            v-for="item in calcTypeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.defaultValue')" prop="defaultValue">
        <el-input-number
          v-model="formData.defaultValue"
          :placeholder="t('systemMgmt.feeItem.defaultValuePlaceholder')"
          :min="0"
          :precision="2"
          controls-position="right"
          style="width: 200px"
        />
        <span class="input-hint">{{ getDefaultValueHint }}</span>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.unit')" prop="unit">
        <el-input
          v-model="formData.unit"
          :placeholder="t('systemMgmt.feeItem.unitPlaceholder')"
          maxlength="20"
          style="width: 200px"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.sortOrder')" prop="sortOrder">
        <el-input-number
          v-model="formData.sortOrder"
          :min="0"
          :max="999"
          controls-position="right"
          style="width: 200px"
        />
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.isRequired')" prop="isRequired">
        <el-switch
          v-model="formData.isRequired"
          :active-value="1"
          :inactive-value="0"
          :active-text="t('common.yes')"
          :inactive-text="t('common.no')"
        />
      </el-form-item>

      <el-form-item :label="t('common.status')" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio :value="1">{{ t('common.enable') }}</el-radio>
          <el-radio :value="0">{{ t('common.disable') }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.remark')" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :rows="3"
          :placeholder="t('systemMgmt.feeItem.remarkPlaceholder')"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="saving" @click="handleSubmit">
          {{ t('common.confirm') }}
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { feeItemApi } from '@/api/system/feeItem'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  feeItem: { type: Object, default: () => ({}) },
  mode: { type: String, default: 'add' } // add, edit
})

const emit = defineEmits(['update:modelValue', 'success'])

const { t } = useI18n()

// 双向绑定
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

// 对话框标题
const dialogTitle = computed(() => {
  return props.mode === 'add' ? t('systemMgmt.feeItem.addItem') : t('systemMgmt.feeItem.editItem')
})

// 表单数据
const formRef = ref()
const saving = ref(false)

const defaultFormData = () => ({
  id: null,
  itemCode: '',
  itemName: '',
  category: null,
  calcType: null,
  defaultValue: null,
  unit: '',
  sortOrder: 0,
  isRequired: 0,
  status: 1,
  remark: ''
})

const formData = ref(defaultFormData())

// 费用类别选项
const categoryOptions = computed(() => [
  { value: 'RENT', label: t('systemMgmt.feeItem.categoryRent') },
  { value: 'PROPERTY', label: t('systemMgmt.feeItem.categoryProperty') },
  { value: 'UTILITY', label: t('systemMgmt.feeItem.categoryUtility') },
  { value: 'DEPOSIT', label: t('systemMgmt.feeItem.categoryDeposit') },
  { value: 'OTHER', label: t('systemMgmt.feeItem.categoryOther') }
])

// 计费方式选项
const calcTypeOptions = computed(() => [
  { value: 'SQM_MONTHLY', label: t('systemMgmt.feeItem.calcTypeSqMonthly') },
  { value: 'FIXED_MONTHLY', label: t('systemMgmt.feeItem.calcTypeFixedMonthly') },
  { value: 'FIXED_ONCE', label: t('systemMgmt.feeItem.calcTypeFixedOnce') },
  { value: 'PERCENT', label: t('systemMgmt.feeItem.calcTypePercent') }
])

// 默认值提示
const getDefaultValueHint = computed(() => {
  const hints = {
    SQM_MONTHLY: t('systemMgmt.feeItem.hintSqMonthly'),
    FIXED_MONTHLY: t('systemMgmt.feeItem.hintFixedMonthly'),
    FIXED_ONCE: t('systemMgmt.feeItem.hintFixedOnce'),
    PERCENT: t('systemMgmt.feeItem.hintPercent')
  }
  return hints[formData.value.calcType] || ''
})

// 表单验证规则
const formRules = {
  itemCode: [
    { required: true, message: t('systemMgmt.feeItem.itemCodeRequired'), trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]*$/, message: t('systemMgmt.feeItem.itemCodePattern'), trigger: 'blur' }
  ],
  itemName: [
    { required: true, message: t('systemMgmt.feeItem.itemNameRequired'), trigger: 'blur' },
    { max: 100, message: t('systemMgmt.feeItem.itemNameLength'), trigger: 'blur' }
  ],
  category: [
    { required: true, message: t('systemMgmt.feeItem.categoryRequired'), trigger: 'change' }
  ],
  calcType: [
    { required: true, message: t('systemMgmt.feeItem.calcTypeRequired'), trigger: 'change' }
  ]
}

// 监听 feeItem 变化
watch(
  () => props.feeItem,
  (newVal) => {
    if (newVal && Object.keys(newVal).length > 0) {
      formData.value = { ...defaultFormData(), ...newVal }
    } else {
      formData.value = defaultFormData()
    }
  },
  { immediate: true, deep: true }
)

// 关闭对话框
const handleClose = () => {
  formRef.value?.resetFields()
  formData.value = defaultFormData()
  visible.value = false
}

// 提交表单
const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
    saving.value = true

    const api = props.mode === 'add' ? feeItemApi.createFeeItem : feeItemApi.updateFeeItem
    const response = await api(formData.value)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'add' ? t('common.createSuccess') : t('common.updateSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    if (error !== false) {
      console.error('Submit fee item failed:', error)
      ElMessage.error(t('common.operationFailed'))
    }
  } finally {
    saving.value = false
  }
}
</script>

<style lang="scss" scoped>
.input-hint {
  margin-left: 10px;
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
