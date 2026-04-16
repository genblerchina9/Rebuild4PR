<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
    width="680px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    class="paymethod-form-dialog"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.methodName')" prop="methodName">
            <el-input
              v-model="formData.methodName"
              :placeholder="t('systemMgmt.paymentMethod.methodNamePlaceholder')"
              maxlength="100"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.methodCode')">
            <el-input :value="mode === 'add' ? '(自动生成)' : formData.methodCode" disabled />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.cycleType')" prop="cycleType">
            <el-select v-model="formData.cycleType" style="width: 100%" :teleported="false" @change="handleCycleTypeChange">
              <el-option :label="t('systemMgmt.paymentMethod.cycleMonth')" value="MONTHLY" />
              <el-option :label="t('systemMgmt.paymentMethod.cycleQuarter')" value="QUARTERLY" />
              <el-option :label="t('systemMgmt.paymentMethod.cycleSemiAnnual')" value="HALF_YEARLY" />
              <el-option :label="t('systemMgmt.paymentMethod.cycleYear')" value="YEARLY" />
              <el-option :label="t('systemMgmt.paymentMethod.cycleCustom')" value="CUSTOM" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.cycleDays')" prop="cycleDays">
            <div class="input-with-unit">
              <el-input
                v-model="formData.cycleDays"
                type="number"
                :min="1"
                :max="formData.cycleUnit === 'MONTHS' ? 12 : 365"
                style="width: 100%"
              />
              <el-select v-model="formData.cycleUnit" style="width: 70px" :teleported="false">
                <el-option :label="t('systemMgmt.paymentMethod.unitMonths')" value="MONTHS" />
                <el-option :label="t('systemMgmt.paymentMethod.unitDays')" value="DAYS" />
              </el-select>
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.dueDateType')">
            <el-select v-model="formData.dueDateType" style="width: 100%" :teleported="false">
              <el-option :label="t('systemMgmt.paymentMethod.dueDateTypeDays')" value="DAYS_AFTER" />
              <el-option :label="t('systemMgmt.paymentMethod.dueDateTypeSpecific')" value="SPECIFIC_DAY" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.dueValue')">
            <div class="input-with-unit">
              <el-input
                v-if="formData.dueDateType === 'DAYS_AFTER'"
                v-model="formData.defaultDueDays"
                type="number"
                :min="1"
                :max="365"
                style="width: 100%"
              />
              <el-input
                v-else
                v-model="formData.dueDate"
                type="number"
                :min="1"
                :max="31"
                style="width: 100%"
              />
              <span class="unit-text">{{ formData.dueDateType === 'DAYS_AFTER' ? t('systemMgmt.paymentMethod.unitDays') : t('systemMgmt.paymentMethod.unitDay') }}</span>
            </div>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.billTiming')" prop="defaultBillType">
            <el-select v-model="formData.defaultBillType" style="width: 100%" :teleported="false">
              <el-option :label="t('systemMgmt.paymentMethod.billCurrent')" value="CURRENT" />
              <el-option :label="t('systemMgmt.paymentMethod.billAdvance')" value="ADVANCE" />
              <el-option :label="t('systemMgmt.paymentMethod.billNext')" value="NEXT" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.billDay')" prop="defaultBillDay">
            <el-select
              v-model="formData.defaultBillDay"
              style="width: 100%"
              :teleported="false"
              :placeholder="t('systemMgmt.paymentMethod.selectBillDay')"
            >
              <el-option
                v-for="day in 31"
                :key="day"
                :label="day + t('systemMgmt.paymentMethod.unitDay')"
                :value="day"
              />
              <el-option
                :label="t('systemMgmt.paymentMethod.endOfMonth')"
                :value="-1"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item :label="t('systemMgmt.paymentMethod.lateFeeEnabled')">
            <el-switch v-model="formData.lateFeeEnabled" />
          </el-form-item>
        </el-col>
      </el-row>

      <template v-if="formData.lateFeeEnabled">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.lateFeeType')" prop="lateFeeType">
              <el-select v-model="formData.lateFeeType" style="width: 100%" :teleported="false">
                <el-option :label="t('systemMgmt.paymentMethod.lateFeeFixed')" value="FIXED" />
                <el-option :label="t('systemMgmt.paymentMethod.lateFeePercentDaily')" value="PERCENT_DAILY" />
                <el-option :label="t('systemMgmt.paymentMethod.lateFeePercentOnce')" value="PERCENT_ONCE" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.lateFeeValue')" prop="lateFeeValue">
              <div class="input-with-unit">
                <el-input
                  v-model="formData.lateFeeValue"
                  type="number"
                  :min="0"
                  style="width: 100%"
                />
                <span class="unit-text">{{ formData.lateFeeType === 'FIXED' ? t('systemMgmt.paymentMethod.yuan') : '%' }}</span>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.lateFeeCap')" prop="lateFeeCap">
              <div class="input-with-unit">
                <el-input
                  v-model="formData.lateFeeCap"
                  type="number"
                  :min="0"
                  style="width: 100%"
                />
                <span class="unit-text">{{ t('systemMgmt.paymentMethod.yuan') }}</span>
              </div>
              <div class="form-hint">{{ t('systemMgmt.paymentMethod.lateFeeCapHint') }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.graceDays')" prop="graceDays">
              <div class="input-with-unit">
                <el-input
                  v-model="formData.graceDays"
                  type="number"
                  :min="0"
                  style="width: 100%"
                />
                <span class="unit-text">{{ t('systemMgmt.paymentMethod.unitDays') }}</span>
              </div>
              <div class="form-hint">{{ t('systemMgmt.paymentMethod.graceDaysHint') }}</div>
            </el-form-item>
          </el-col>
        </el-row>
      </template>

      <el-row :gutter="20">
        <el-col :span="24">
          <el-form-item :label="t('common.remark')">
            <el-input
              v-model="formData.remark"
              type="textarea"
              :rows="2"
              :placeholder="t('common.remarkPlaceholder')"
              maxlength="500"
              show-word-limit
            />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
      <el-button type="primary" :loading="saving" @click="handleSubmit">{{ t('common.confirm') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { paymentMethodApi } from '@/api/system/paymentMethod'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  paymentMethod: { type: Object, default: () => null },
  mode: { type: String, default: 'add' } // add | edit
})

const emit = defineEmits(['update:modelValue', 'success'])

const { t } = useI18n()

// 对话框可见性
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

// 对话框标题
const dialogTitle = computed(() => {
  return props.mode === 'edit'
    ? t('systemMgmt.paymentMethod.editMethod')
    : t('systemMgmt.paymentMethod.addMethod')
})

// 表单引用
const formRef = ref(null)
const saving = ref(false)

// 表单数据
const formData = ref(getDefaultFormData())

// 表单校验规则
const formRules = {
  methodCode: [
    { required: true, message: t('systemMgmt.paymentMethod.methodCodeRequired'), trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]+$/, message: t('systemMgmt.paymentMethod.methodCodePattern'), trigger: 'blur' }
  ],
  methodName: [
    { required: true, message: t('systemMgmt.paymentMethod.methodNameRequired'), trigger: 'blur' }
  ],
  cycleType: [
    { required: true, message: t('systemMgmt.paymentMethod.cycleTypeRequired'), trigger: 'change' }
  ],
  cycleDays: [
    { required: true, message: t('systemMgmt.paymentMethod.cycleDaysRequired'), trigger: 'blur' }
  ],
  defaultBillType: [
    { required: true, message: t('systemMgmt.paymentMethod.billTimingRequired'), trigger: 'change' }
  ]
}

// 默认表单数据
function getDefaultFormData() {
  return {
    id: null,
    methodCode: '',
    methodName: '',
    cycleDays: 1,
    cycleType: 'MONTHLY',
    cycleUnit: 'MONTHS', // MONTHS-按月计算，DAYS-按固定天数
    defaultDueDays: null,
    dueDateType: 'DAYS_AFTER', // DAYS_AFTER-指定天数，SPECIFIC_DAY-指定日期
    dueDate: 25,
    defaultBillType: 'CURRENT',
    defaultBillDay: 25, // -1表示月末
    lateFeeEnabled: false,
    lateFeeType: 'PERCENT_DAILY',
    lateFeeValue: 0,
    lateFeeCap: 0,
    graceDays: 0,
    status: 1,
    remark: ''
  }
}

// 周期类型变更
const handleCycleTypeChange = (type) => {
  const cycleDaysMap = {
    MONTHLY: 1,
    QUARTERLY: 3,
    HALF_YEARLY: 6,
    YEARLY: 12,
    CUSTOM: 1,
    ONE_TIME: 0
  }
  formData.value.cycleDays = cycleDaysMap[type] || 1
  // 预设类型自动切换到按月计算，自定义类型保持当前单位
  if (type !== 'CUSTOM') {
    formData.value.cycleUnit = 'MONTHS'
  }
}

// 监听 paymentMethod 变化
watch(
  () => props.paymentMethod,
  (val) => {
    if (val && props.mode === 'edit') {
      formData.value = { ...getDefaultFormData(), ...val }
    } else {
      formData.value = getDefaultFormData()
    }
  },
  { immediate: true }
)

// 关闭对话框
const handleClose = () => {
  visible.value = false
  formRef.value?.resetFields()
  formData.value = getDefaultFormData()
}

// 提交表单
const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
    saving.value = true

    const api = props.mode === 'edit'
      ? paymentMethodApi.update
      : paymentMethodApi.create

    // 转换布尔值为整数（后端 lateFeeEnabled 是 Integer 类型）
    const submitData = {
      ...formData.value,
      lateFeeEnabled: formData.value.lateFeeEnabled ? 1 : 0
    }
    const response = await api(submitData)

    if (response.code === 200) {
      ElMessage.success(props.mode === 'edit' ? t('common.editSuccess') : t('common.addSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('common.operationFailed'))
    }
  } catch (error) {
    if (error !== false) {
      console.error('Submit payment method failed:', error)
      ElMessage.error(error.message || t('common.operationFailed'))
    }
  } finally {
    saving.value = false
  }
}
</script>

<style lang="scss" scoped>
.form-hint {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 4px;
  line-height: 1.4;
}

.input-with-unit {
  display: flex;
  gap: 8px;

  .el-input {
    flex: 1;
  }

  .el-select {
    width: 70px;
    flex-shrink: 0;
  }
}

.unit-text {
  display: flex;
  align-items: center;
  padding: 0 12px;
  color: var(--text-secondary);
  font-size: 14px;
  background: var(--bg-page);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-base);
  flex-shrink: 0;
}
</style>

<style lang="scss">
.paymethod-form-dialog {
  .el-dialog__body {
    max-height: 65vh;
    overflow-y: auto;
    padding-top: 16px;
    padding-bottom: 8px;
  }
}
</style>
