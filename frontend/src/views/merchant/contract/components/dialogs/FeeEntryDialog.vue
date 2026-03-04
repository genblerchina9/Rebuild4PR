<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.contract.monthlyFee.addFee')"
    width="560px"
    :close-on-click-modal="false"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="100px"
      size="default"
    >
      <el-form-item :label="t('merchant.contract.monthlyFee.feeItem')" prop="feeItemId">
        <el-select
          v-model="form.feeItemId"
          :placeholder="t('common.selectPlaceholder')"
          :teleported="false"
          style="width: 100%"
        >
          <el-option
            v-for="item in feeItemOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item :label="t('merchant.contract.monthlyFee.feeType')" prop="feeType">
        <el-radio-group v-model="form.feeType">
          <el-radio value="NORMAL">{{ t('merchant.contract.monthlyFee.feeTypeNormal') }}</el-radio>
          <el-radio value="ADJUST">{{ t('merchant.contract.monthlyFee.feeTypeAdjust') }}</el-radio>
          <el-radio value="REDUCE">{{ t('merchant.contract.monthlyFee.feeTypeReduce') }}</el-radio>
          <el-radio value="SUPPLEMENT">{{ t('merchant.contract.monthlyFee.feeTypeSupplement') }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item :label="t('merchant.contract.monthlyFee.yearMonth')" prop="yearMonth">
        <el-date-picker
          v-model="form.yearMonth"
          type="month"
          :placeholder="t('common.selectPlaceholder')"
          value-format="YYYY-MM"
          style="width: 100%"
          :teleported="false"
        />
      </el-form-item>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item :label="t('merchant.contract.monthlyFee.billDateLabel')" prop="billDate">
            <el-date-picker
              v-model="form.billDate"
              type="date"
              :placeholder="t('common.selectPlaceholder')"
              value-format="YYYY-MM-DD"
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('merchant.contract.monthlyFee.dueDateLabel')" prop="dueDate">
            <el-date-picker
              v-model="form.dueDate"
              type="date"
              :placeholder="t('common.selectPlaceholder')"
              value-format="YYYY-MM-DD"
              style="width: 100%"
              :teleported="false"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item :label="t('merchant.contract.monthlyFee.inputAmount')" prop="amount">
        <el-input-number
          v-model="form.amount"
          :placeholder="t('merchant.contract.monthlyFee.inputAmountPlaceholder')"
          :precision="2"
          :controls="false"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item :label="t('merchant.contract.monthlyFee.remark')">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="2"
          :placeholder="t('common.inputPlaceholder')"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ t('merchant.contract.monthlyFee.saveAndClose') }}
        </el-button>
        <el-button type="success" :loading="submittingAndGenerate" @click="handleSubmitAndGenerate">
          {{ t('merchant.contract.monthlyFee.saveAndGenerate') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { addManualFee } from '@/api/merchant/contractMonthlyFee'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  contractId: { type: [String, Number], default: null },
  formData: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['update:visible', 'success'])

// 弹窗控制
const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

// 表单
const formRef = ref()
const form = ref({
  feeItemId: null,
  feeType: 'NORMAL',
  yearMonth: '',
  billDate: '',
  dueDate: '',
  amount: null,
  remark: ''
})

const submitting = ref(false)
const submittingAndGenerate = ref(false)

// 费用项选项（TODO: 从后端获取）
const feeItemOptions = computed(() => [
  { label: t('merchant.contract.monthlyFee.rent'), value: 1 },
  { label: t('merchant.contract.monthlyFee.managementFee'), value: 2 },
  { label: t('merchant.contract.monthlyFee.promotionFund'), value: 3 },
  { label: t('merchant.contract.monthlyFee.deposit'), value: 4 }
])

// 验证规则
const rules = computed(() => ({
  feeItemId: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ],
  feeType: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ],
  yearMonth: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ],
  billDate: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ],
  dueDate: [
    { required: true, message: t('common.selectPlaceholder'), trigger: 'change' }
  ],
  amount: [
    { required: true, message: t('common.inputPlaceholder'), trigger: 'blur' }
  ]
}))

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const response = await addManualFee({
      contractId: props.contractId,
      ...form.value
    })
    if (response.code === 200) {
      ElMessage.success(t('merchant.contract.monthlyFee.addFeeSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('merchant.contract.monthlyFee.addFeeFailed'))
    }
  } catch (error) {
    console.error('Add manual fee failed:', error)
    ElMessage.error(t('merchant.contract.monthlyFee.addFeeFailed'))
  } finally {
    submitting.value = false
  }
}

// 提交并生成账单
const handleSubmitAndGenerate = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submittingAndGenerate.value = true
  try {
    const response = await addManualFee({
      contractId: props.contractId,
      ...form.value,
      generateBill: true
    })
    if (response.code === 200) {
      ElMessage.success(t('merchant.contract.monthlyFee.addFeeSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('merchant.contract.monthlyFee.addFeeFailed'))
    }
  } catch (error) {
    console.error('Add manual fee failed:', error)
    ElMessage.error(t('merchant.contract.monthlyFee.addFeeFailed'))
  } finally {
    submittingAndGenerate.value = false
  }
}

// 关闭
const handleClose = () => {
  formRef.value?.resetFields()
  dialogVisible.value = false
}

// 重置表单
const resetForm = () => {
  form.value = {
    feeItemId: null,
    feeType: 'NORMAL',
    yearMonth: '',
    billDate: '',
    dueDate: '',
    amount: null,
    remark: ''
  }
}

// 监听弹窗打开
watch(() => props.visible, (val) => {
  if (val) {
    resetForm()
  }
})
</script>

<style lang="scss" scoped>
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
