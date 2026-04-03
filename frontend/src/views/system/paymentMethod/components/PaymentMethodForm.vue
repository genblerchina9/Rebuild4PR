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
      label-width="120px"
    >
      <!-- 基本信息 -->
      <div class="form-section">
        <div class="section-title">{{ t('systemMgmt.paymentMethod.basicInfo') }}</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.methodCode')" prop="methodCode">
              <el-input
                v-model="formData.methodCode"
                :placeholder="t('systemMgmt.paymentMethod.methodCodePlaceholder')"
                :disabled="mode === 'edit'"
                maxlength="50"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.methodName')" prop="methodName">
              <el-input
                v-model="formData.methodName"
                :placeholder="t('systemMgmt.paymentMethod.methodNamePlaceholder')"
                maxlength="100"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 付款周期设置 -->
      <div class="form-section">
        <div class="section-title">{{ t('systemMgmt.paymentMethod.cycleSettings') }}</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.cycleType')" prop="cycleType">
              <el-select v-model="formData.cycleType" style="width: 100%" :teleported="false" @change="handleCycleTypeChange">
                <el-option :label="t('systemMgmt.paymentMethod.cycleMonth')" value="MONTH" />
                <el-option :label="t('systemMgmt.paymentMethod.cycleQuarter')" value="QUARTER" />
                <el-option :label="t('systemMgmt.paymentMethod.cycleSemiAnnual')" value="SEMI_ANNUAL" />
                <el-option :label="t('systemMgmt.paymentMethod.cycleYear')" value="YEAR" />
                <el-option :label="t('systemMgmt.paymentMethod.cycleCustom')" value="CUSTOM" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.cycleDays')" prop="cycleDays">
              <el-input-number
                v-model="formData.cycleDays"
                :min="1"
                :max="365"
                :disabled="formData.cycleType !== 'CUSTOM'"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.defaultDueDay')" prop="defaultDueDay">
              <el-input-number
                v-model="formData.defaultDueDay"
                :min="1"
                :max="28"
                controls-position="right"
                style="width: 100%"
              />
              <div class="form-hint">{{ t('systemMgmt.paymentMethod.defaultDueDayHint') }}</div>
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 出单设置 -->
      <div class="form-section">
        <div class="section-title">{{ t('systemMgmt.paymentMethod.billSettings') }}</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.billTiming')" prop="billTiming">
              <el-select v-model="formData.billTiming" style="width: 100%" :teleported="false">
                <el-option :label="t('systemMgmt.paymentMethod.billCurrent')" value="CURRENT" />
                <el-option :label="t('systemMgmt.paymentMethod.billAdvance')" value="ADVANCE" />
                <el-option :label="t('systemMgmt.paymentMethod.billNext')" value="NEXT" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('systemMgmt.paymentMethod.billAdvanceDays')" prop="billAdvanceDays">
              <el-input-number
                v-model="formData.billAdvanceDays"
                :min="0"
                :max="90"
                :disabled="formData.billTiming !== 'ADVANCE'"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 滞纳金设置 -->
      <div class="form-section">
        <div class="section-title">{{ t('systemMgmt.paymentMethod.lateFeeSettings') }}</div>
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
                <el-input-number
                  v-model="formData.lateFeeValue"
                  :min="0"
                  :precision="formData.lateFeeType === 'FIXED' ? 2 : 4"
                  controls-position="right"
                  style="width: 100%"
                >
                  <template #append>
                    {{ formData.lateFeeType === 'FIXED' ? t('systemMgmt.paymentMethod.yuan') : '%' }}
                  </template>
                </el-input-number>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="t('systemMgmt.paymentMethod.lateFeeCap')" prop="lateFeeCap">
                <el-input-number
                  v-model="formData.lateFeeCap"
                  :min="0"
                  :precision="2"
                  controls-position="right"
                  style="width: 100%"
                />
                <div class="form-hint">{{ t('systemMgmt.paymentMethod.lateFeeCapHint') }}</div>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('systemMgmt.paymentMethod.graceDays')" prop="graceDays">
                <el-input-number
                  v-model="formData.graceDays"
                  :min="0"
                  :max="365"
                  controls-position="right"
                  style="width: 100%"
                />
                <div class="form-hint">{{ t('systemMgmt.paymentMethod.graceDaysHint') }}</div>
              </el-form-item>
            </el-col>
          </el-row>
        </template>
      </div>

      <!-- 其他设置 -->
      <div class="form-section">
        <div class="section-title">{{ t('systemMgmt.paymentMethod.otherSettings') }}</div>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item :label="t('common.remark')">
              <el-input
                v-model="formData.remark"
                type="textarea"
                :rows="3"
                :placeholder="t('common.remarkPlaceholder')"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>
          </el-col>
        </el-row>
      </div>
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
  billTiming: [
    { required: true, message: t('systemMgmt.paymentMethod.billTimingRequired'), trigger: 'change' }
  ]
}

// 默认表单数据
function getDefaultFormData() {
  return {
    id: null,
    methodCode: '',
    methodName: '',
    cycleDays: 30,
    cycleType: 'MONTH',
    defaultDueDay: 5,
    billTiming: 'CURRENT',
    billAdvanceDays: 0,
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
    MONTH: 30,
    QUARTER: 90,
    SEMI_ANNUAL: 180,
    YEAR: 365,
    CUSTOM: 30
  }
  formData.value.cycleDays = cycleDaysMap[type] || 30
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

    const response = await api(formData.value)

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
.form-section {
  margin-bottom: 20px;

  &:last-child {
    margin-bottom: 0;
  }
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  padding: 8px 0;
  margin-bottom: 12px;
  border-bottom: 1px solid var(--border-light);
}

.form-hint {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 4px;
  line-height: 1.4;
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
