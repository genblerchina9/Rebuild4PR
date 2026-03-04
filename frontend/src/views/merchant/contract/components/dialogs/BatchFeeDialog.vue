<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.contract.monthlyFee.batchAddFee')"
    width="800px"
    :close-on-click-modal="false"
  >
    <el-steps :active="currentStep" finish-status="success" simple class="steps-bar">
      <el-step :title="t('merchant.contract.monthlyFee.selectContracts')" />
      <el-step :title="t('merchant.contract.monthlyFee.feeItem')" />
    </el-steps>

    <!-- 步骤1: 选择合同 -->
    <div v-show="currentStep === 0" class="step-content">
      <div class="filter-bar">
        <el-input
          v-model="searchKeyword"
          :placeholder="t('merchant.contract.monthlyFee.searchMerchant')"
          clearable
          style="width: 200px"
        />
      </div>
      <el-table
        ref="contractTableRef"
        :data="filteredContracts"
        border
        stripe
        size="small"
        max-height="300"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" />
        <el-table-column prop="contractNo" :label="t('merchant.contract.contractNo')" width="140" />
        <el-table-column prop="merchantName" :label="t('merchant.contract.merchantName')" min-width="120" />
        <el-table-column prop="assetName" :label="t('merchant.contract.shopName')" width="100" />
        <el-table-column prop="standardRent" :label="t('merchant.contract.standardRent')" width="100" align="right" />
      </el-table>
      <div class="selection-info" v-if="selectedContracts.length > 0">
        {{ t('merchant.contract.monthlyFee.selectedContracts', { count: selectedContracts.length }) }}
      </div>
    </div>

    <!-- 步骤2: 设置费用信息 -->
    <div v-show="currentStep === 1" class="step-content">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        size="default"
      >
        <el-row :gutter="16">
          <el-col :span="12">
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
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.contract.monthlyFee.feeType')" prop="feeType">
              <el-radio-group v-model="form.feeType">
                <el-radio value="NORMAL">{{ t('merchant.contract.monthlyFee.feeTypeNormal') }}</el-radio>
                <el-radio value="REDUCE">{{ t('merchant.contract.monthlyFee.feeTypeReduce') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="8">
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
          </el-col>
          <el-col :span="8">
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
          <el-col :span="8">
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

        <el-form-item :label="t('merchant.contract.monthlyFee.amountMode')" prop="amountMode">
          <el-radio-group v-model="form.amountMode">
            <el-radio value="FIXED">{{ t('merchant.contract.monthlyFee.amountModeFixed') }}</el-radio>
            <el-radio value="RATIO">{{ t('merchant.contract.monthlyFee.amountModeRatio') }}</el-radio>
            <el-radio value="AREA">{{ t('merchant.contract.monthlyFee.amountModeArea') }}</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item :label="t('merchant.contract.monthlyFee.inputAmount')" prop="amount">
          <el-input-number
            v-model="form.amount"
            :placeholder="getAmountPlaceholder"
            :precision="2"
            :controls="false"
            style="width: 200px"
          />
          <span class="amount-hint">{{ getAmountHint }}</span>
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

      <div class="preview-info">
        {{ t('merchant.contract.monthlyFee.batchPreview', {
          count: selectedContracts.length,
          amount: formatMoney(previewTotalAmount)
        }) }}
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button v-if="currentStep > 0" @click="currentStep--">{{ t('common.prev') }}</el-button>
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button v-if="currentStep === 0" type="primary" :disabled="selectedContracts.length === 0" @click="currentStep++">
          {{ t('common.next') }}
        </el-button>
        <el-button v-if="currentStep === 1" type="primary" :loading="submitting" @click="handleSubmit">
          {{ t('common.confirm') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { batchAddFee } from '@/api/merchant/contractMonthlyFee'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  contractId: { type: [String, Number], default: null }
})

const emit = defineEmits(['update:visible', 'success'])

// 弹窗控制
const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

// 状态
const currentStep = ref(0)
const searchKeyword = ref('')
const selectedContracts = ref([])
const contractTableRef = ref()
const submitting = ref(false)

// 模拟合同列表（TODO: 从后端获取）
const contractList = ref([
  { id: 1, contractNo: 'HT-001', merchantName: '示例商户1', assetName: 'A-101', standardRent: 10000 },
  { id: 2, contractNo: 'HT-002', merchantName: '示例商户2', assetName: 'A-102', standardRent: 15000 },
  { id: 3, contractNo: 'HT-003', merchantName: '示例商户3', assetName: 'A-103', standardRent: 12000 }
])

// 筛选后的合同列表
const filteredContracts = computed(() => {
  if (!searchKeyword.value) return contractList.value
  const keyword = searchKeyword.value.toLowerCase()
  return contractList.value.filter(item =>
    item.contractNo.toLowerCase().includes(keyword) ||
    item.merchantName.toLowerCase().includes(keyword)
  )
})

// 表单
const formRef = ref()
const form = ref({
  feeItemId: null,
  feeType: 'REDUCE',
  yearMonth: '',
  billDate: '',
  dueDate: '',
  amountMode: 'FIXED',
  amount: null,
  remark: ''
})

// 费用项选项
const feeItemOptions = computed(() => [
  { label: t('merchant.contract.monthlyFee.rent'), value: 1 },
  { label: t('merchant.contract.monthlyFee.managementFee'), value: 2 },
  { label: t('merchant.contract.monthlyFee.promotionFund'), value: 3 }
])

// 验证规则
const rules = computed(() => ({
  feeItemId: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
  feeType: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
  yearMonth: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
  billDate: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
  dueDate: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
  amountMode: [{ required: true, message: t('common.selectPlaceholder'), trigger: 'change' }],
  amount: [{ required: true, message: t('common.inputPlaceholder'), trigger: 'blur' }]
}))

// 金额占位符
const getAmountPlaceholder = computed(() => {
  switch (form.value.amountMode) {
    case 'FIXED':
      return t('merchant.contract.monthlyFee.amountModeFixedPlaceholder')
    case 'RATIO':
      return t('merchant.contract.monthlyFee.amountModeRatioPlaceholder')
    case 'AREA':
      return t('merchant.contract.monthlyFee.amountModeAreaPlaceholder')
    default:
      return ''
  }
})

// 金额提示
const getAmountHint = computed(() => {
  switch (form.value.amountMode) {
    case 'FIXED':
      return '元/户'
    case 'RATIO':
      return '%'
    case 'AREA':
      return '元/㎡'
    default:
      return ''
  }
})

// 预览总金额
const previewTotalAmount = computed(() => {
  if (!form.value.amount || selectedContracts.value.length === 0) return 0
  const count = selectedContracts.value.length
  switch (form.value.amountMode) {
    case 'FIXED':
      return form.value.amount * count
    case 'RATIO':
      return selectedContracts.value.reduce((sum, c) => sum + c.standardRent * form.value.amount / 100, 0)
    case 'AREA':
      return form.value.amount * count * 100 // 假设面积100
    default:
      return 0
  }
})

// 格式化金额
const formatMoney = (value) => {
  if (value === null || value === undefined) return '-'
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 选择变更
const handleSelectionChange = (selection) => {
  selectedContracts.value = selection
}

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const response = await batchAddFee({
      contractIds: selectedContracts.value.map(c => c.id),
      ...form.value
    })
    if (response.code === 200) {
      ElMessage.success(t('merchant.contract.monthlyFee.batchAddSuccess'))
      emit('success')
      handleClose()
    } else {
      ElMessage.error(response.message || t('merchant.contract.monthlyFee.batchAddFailed'))
    }
  } catch (error) {
    console.error('Batch add fee failed:', error)
    ElMessage.error(t('merchant.contract.monthlyFee.batchAddFailed'))
  } finally {
    submitting.value = false
  }
}

// 关闭
const handleClose = () => {
  currentStep.value = 0
  selectedContracts.value = []
  searchKeyword.value = ''
  formRef.value?.resetFields()
  dialogVisible.value = false
}

// 监听弹窗打开
watch(() => props.visible, (val) => {
  if (val) {
    currentStep.value = 0
    selectedContracts.value = []
  }
})
</script>

<style lang="scss" scoped>
.steps-bar {
  margin-bottom: 20px;
}

.step-content {
  min-height: 300px;
}

.filter-bar {
  margin-bottom: 12px;
}

.selection-info {
  margin-top: 12px;
  padding: 8px 12px;
  background: var(--bg-info-light);
  border-radius: 4px;
  color: #2563eb;
  font-size: 13px;
}

.preview-info {
  margin-top: 16px;
  padding: 12px 16px;
  background: var(--bg-success-light);
  border-radius: 8px;
  color: #16a34a;
  font-size: 14px;
  font-weight: 500;
}

.amount-hint {
  margin-left: 8px;
  color: var(--text-secondary);
  font-size: 12px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
