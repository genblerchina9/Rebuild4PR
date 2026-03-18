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

      <el-divider content-position="left">{{ t('systemMgmt.feeItem.invoiceSettings') }}</el-divider>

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
        <div class="input-hint" style="margin-top: 5px;">
          {{ formData.taxCodeId ? `${t('systemMgmt.feeItem.invoiceGoodsName')}: ${taxCodePreview.name}, ${t('systemMgmt.feeItem.taxRate')}: ${taxCodePreview.taxRate}` : '' }}
        </div>
      </el-form-item>

      <!-- 开票名目和税率改为只读展示，由税收分类编码自动填充 -->
      <el-form-item :label="t('systemMgmt.feeItem.invoiceGoodsName')">
        <el-input
          v-model="formData.invoiceGoodsName"
          :placeholder="t('systemMgmt.feeItem.invoiceGoodsNamePlaceholder')"
          maxlength="100"
          readonly
          style="width: 100%; background: var(--el-fill-color-light);"
        />
        <div class="input-hint">{{ t('systemMgmt.feeItem.autoFromTaxCode') }}</div>
      </el-form-item>

      <el-form-item :label="t('systemMgmt.feeItem.taxRate')">
        <el-input-number
          v-model="formData.taxRate"
          :min="0"
          :max="1"
          :precision="4"
          :step="0.01"
          controls-position="right"
          style="width: 160px"
          readonly
        />
        <div class="input-hint">{{ t('systemMgmt.feeItem.autoFromTaxCode') }}</div>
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
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { feeItemApi } from '@/api/system/feeItem'
import { taxClassifyCodeApi } from '@/api/system/taxClassifyCode'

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
  itemCategory: null,
  calcType: null,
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

// 费用类别选项
const categoryOptions = computed(() => [
  { value: 'RENTAL', label: t('systemMgmt.feeItem.categoryRent') },
  { value: 'PROPERTY', label: t('systemMgmt.feeItem.categoryProperty') },
  { value: 'UTILITY', label: t('systemMgmt.feeItem.categoryUtility') },
  { value: 'DEPOSIT', label: t('systemMgmt.feeItem.categoryDeposit') },
  { value: 'MARKETING', label: t('systemMgmt.feeItem.categoryMarketing') },
  { value: 'INTENTION', label: t('systemMgmt.feeItem.categoryIntention') },
  { value: 'OTHER', label: t('systemMgmt.feeItem.categoryOther') }
])

// 计费方式选项（与数据库枚举值一致）
const calcTypeOptions = computed(() => [
  { value: 'FIXED', label: '固定金额' },
  { value: 'PER_AREA', label: '按面积' },
  { value: 'PERCENT', label: '按比例' }
])

// 税收分类编码选项
const taxCodeOptions = ref([])

// 税收分类编码预览（用于显示当前选中的税收分类信息）
const taxCodePreview = ref({ name: '', taxRate: '' })

// 加载税收分类编码选项
const loadTaxCodeOptions = async () => {
  try {
    const response = await taxClassifyCodeApi.listLeafCodes()
    if (response.code === 200) {
      taxCodeOptions.value = response.data || []
      // 加载完成后，如果当前有选中的 taxCodeId，更新预览
      if (formData.value.taxCodeId) {
        updateTaxCodePreview(formData.value.taxCodeId)
      }
    }
  } catch (error) {
    console.error('Failed to load tax code options:', error)
  }
}

// 税收分类编码选择变化处理
const handleTaxCodeChange = (taxCodeId) => {
  const selected = taxCodeOptions.value.find(item => item.id === taxCodeId)
  if (selected) {
    // 自动填充开票名目（使用税收分类名称）
    formData.value.invoiceGoodsName = selected.name
    // 自动填充编码和税率
    formData.value.taxClassifyCode = selected.code
    if (selected.taxRate !== null && selected.taxRate !== undefined) {
      formData.value.taxRate = selected.taxRate
    }
    // 更新预览
    updateTaxCodePreview(taxCodeId)
  } else {
    // 清空时重置预览
    taxCodePreview.value = { name: '', taxRate: '' }
  }
}

// 更新税收分类预览
const updateTaxCodePreview = (taxCodeId) => {
  const selected = taxCodeOptions.value.find(item => item.id === taxCodeId)
  if (selected) {
    taxCodePreview.value = {
      name: selected.name,
      taxRate: selected.taxRate !== null ? (selected.taxRate * 100).toFixed(2) + '%' : '-'
    }
  }
}

// 默认值提示
const getDefaultValueHint = computed(() => {
  const hints = {
    'PER_AREA': '按面积计算，单价×面积',
    'FIXED': '固定金额，每月固定值',
    'PERCENT': '按比例计算，基数×比例'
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
  itemCategory: [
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
      // 编辑模式下，如果有 taxCodeId，需要更新预览
      if (newVal.taxCodeId && taxCodeOptions.value.length > 0) {
        updateTaxCodePreview(newVal.taxCodeId)
      }
    } else {
      formData.value = defaultFormData()
      taxCodePreview.value = { name: '', taxRate: '' }
    }
  },
  { immediate: true, deep: true }
)

// 监听 taxCodeId 变化，更新预览
watch(
  () => formData.value.taxCodeId,
  (newTaxCodeId) => {
    if (newTaxCodeId) {
      updateTaxCodePreview(newTaxCodeId)
    } else {
      taxCodePreview.value = { name: '', taxRate: '' }
    }
  }
)

// 组件挂载时加载税收分类编码选项
onMounted(() => {
  loadTaxCodeOptions()
})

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
    // Element Plus validate() 验证失败时 reject 一个字段错误对象（如 {calcType: [...]}）
    // 这是正常的校验流程，只对真实异常（有 message 属性）才提示并打印日志
    if (error && error.message) {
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
