<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
    width="700px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    class="feeitem-form-dialog"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.itemCode')" prop="itemCode">
            <el-input
              v-model="formData.itemCode"
              :placeholder="t('systemMgmt.feeItem.itemCodePlaceholder')"
              :disabled="mode === 'edit'"
              maxlength="50"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.itemName')" prop="itemName">
            <el-input
              v-model="formData.itemName"
              :placeholder="t('systemMgmt.feeItem.itemNamePlaceholder')"
              maxlength="100"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.category')" prop="itemCategory">
            <el-select
              v-model="formData.itemCategory"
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
        </el-col>
        <el-col :span="12">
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
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.feeAttribute')" prop="feeAttribute">
            <el-select
              v-model="formData.feeAttribute"
              :placeholder="t('systemMgmt.feeItem.feeAttributePlaceholder')"
              style="width: 100%"
              :teleported="false"
            >
              <el-option value="COST" :label="t('systemMgmt.feeItem.feeAttributeCost')" />
              <el-option value="FEE" :label="t('systemMgmt.feeItem.feeAttributeFee')" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.collectionMethod')" prop="collectionMethod">
            <el-select
              v-model="formData.collectionMethod"
              :placeholder="t('systemMgmt.feeItem.collectionMethodPlaceholder')"
              style="width: 100%"
              :teleported="false"
            >
              <el-option value="DEDUCT" :label="t('systemMgmt.feeItem.collectionMethodDeduct')" />
              <el-option value="CASH" :label="t('systemMgmt.feeItem.collectionMethodCash')" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.defaultValue')" prop="defaultValue">
            <el-input-number
              v-model="formData.defaultValue"
              :placeholder="t('systemMgmt.feeItem.defaultValuePlaceholder')"
              :min="0"
              :precision="2"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.unit')" prop="unit">
            <el-input
              v-model="formData.unit"
              :placeholder="t('systemMgmt.feeItem.unitPlaceholder')"
              maxlength="20"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.sortOrder')" prop="sortOrder">
            <el-input-number
              v-model="formData.sortOrder"
              :min="0"
              :max="999"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('common.status')" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio :value="1">{{ t('common.enable') }}</el-radio>
              <el-radio :value="0">{{ t('common.disable') }}</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <el-divider content-position="left">{{ t('systemMgmt.feeItem.invoiceSettings') }}</el-divider>

      <el-row :gutter="20">
        <el-col :span="24">
          <el-form-item :label="t('systemMgmt.feeItem.taxClassifyCode')" prop="taxCodeId">
            <el-select
              v-model="formData.taxCodeId"
              :placeholder="t('systemMgmt.feeItem.selectTaxClassifyCode')"
              filterable
              style="width: 100%"
              :teleported="false"
              @change="handleTaxCodeChange"
            >
              <el-option
                v-for="item in taxCodeOptions"
                :key="item.id"
                :label="`${item.name} (${item.code})`"
                :value="item.id"
              >
                <span style="float: left">{{ item.name }}</span>
                <span style="float: right; color: var(--el-text-color-secondary); font-size: 13px">
                  {{ item.code }}
                </span>
              </el-option>
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.invoiceGoodsName')">
            <el-input
              v-model="formData.invoiceGoodsName"
              :placeholder="t('systemMgmt.feeItem.invoiceGoodsNamePlaceholder')"
              maxlength="100"
              readonly
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.feeItem.taxRate')">
            <el-input-number
              v-model="formData.taxRate"
              :min="0"
              :max="1"
              :precision="4"
              :step="0.01"
              controls-position="right"
              style="width: 100%"
              readonly
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="24">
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
        </el-col>
      </el-row>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="saving" @click="handleSubmit">
        {{ t('common.confirm') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { feeItemApi } from '@/api/system/feeItem'
import { taxClassifyCodeApi } from '@/api/system/taxClassifyCode'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  feeItem: { type: Object, default: () => ({}) },
  mode: { type: String, default: 'add' }
})

const emit = defineEmits(['update:modelValue', 'success'])

const { t } = useI18n()

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const dialogTitle = computed(() => {
  return props.mode === 'add' ? t('systemMgmt.feeItem.addItem') : t('systemMgmt.feeItem.editItem')
})

const formRef = ref()
const saving = ref(false)

const defaultFormData = () => ({
  id: null,
  itemCode: '',
  itemName: '',
  itemCategory: null,
  calcType: null,
  feeAttribute: 'FEE',
  collectionMethod: 'DEDUCT',
  defaultValue: null,
  unit: '',
  invoiceGoodsName: '',
  taxCodeId: null,
  taxClassifyCode: '',
  taxRate: null,
  sortOrder: 0,
  status: 1,
  remark: ''
})

const formData = ref(defaultFormData())

const categoryOptions = computed(() => [
  { value: 'RENTAL', label: t('systemMgmt.feeItem.categoryRent') },
  { value: 'PROPERTY', label: t('systemMgmt.feeItem.categoryProperty') },
  { value: 'UTILITY', label: t('systemMgmt.feeItem.categoryUtility') },
  { value: 'DEPOSIT', label: t('systemMgmt.feeItem.categoryDeposit') },
  { value: 'MARKETING', label: t('systemMgmt.feeItem.categoryMarketing') },
  { value: 'INTENTION', label: t('systemMgmt.feeItem.categoryIntention') },
  { value: 'OTHER', label: t('systemMgmt.feeItem.categoryOther') }
])

const calcTypeOptions = computed(() => [
  { value: 'FIXED', label: '固定金额' },
  { value: 'PER_AREA', label: '按面积' },
  { value: 'PERCENT', label: '按比例' }
])

const taxCodeOptions = ref([])

const handleTaxCodeChange = (taxCodeId) => {
  const selected = taxCodeOptions.value.find(item => item.id === taxCodeId)
  if (selected) {
    formData.value.invoiceGoodsName = selected.name
    formData.value.taxClassifyCode = selected.code
    if (selected.taxRate !== null && selected.taxRate !== undefined) {
      formData.value.taxRate = selected.taxRate
    }
  }
}

const formRules = {
  itemCode: [
    { required: true, message: t('systemMgmt.feeItem.itemCodeRequired'), trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]*$/, message: t('systemMgmt.feeItem.itemCodePattern'), trigger: 'blur' }
  ],
  itemName: [
    { required: true, message: t('systemMgmt.feeItem.itemNameRequired'), trigger: 'blur' },
    { max: 100, message: t('systemMgmt.feeItem.itemNameLength'), trigger: 'blur' }
  ],
  itemCategory: [
    { required: true, message: t('systemMgmt.feeItem.categoryRequired'), trigger: 'change' }
  ],
  calcType: [
    { required: true, message: t('systemMgmt.feeItem.calcTypeRequired'), trigger: 'change' }
  ]
}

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

onMounted(() => {
  taxClassifyCodeApi.listLeafCodes().then(res => {
    if (res.code === 200) {
      taxCodeOptions.value = res.data || []
    }
  }).catch(err => console.error('Failed to load tax code options:', err))
})

const handleClose = () => {
  formRef.value?.resetFields()
  formData.value = defaultFormData()
  visible.value = false
}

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
    if (error && error.message) {
      console.error('Submit fee item failed:', error)
      ElMessage.error(t('common.operationFailed'))
    }
  } finally {
    saving.value = false
  }
}
</script>

<style lang="scss">
.feeitem-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
