<template>
  <div class="deposit-panel">
    <!-- 费用项目参考（从系统配置只读加载） -->
    <div class="section-header">
      <span class="section-title">{{ t('merchant.intention.deposit.feeConfig') }}</span>
      <el-tag type="info" size="small">{{ t('merchant.intention.deposit.systemConfig') }}</el-tag>
    </div>

    <!-- 费用项目表格（只读） -->
    <el-table
      :data="feeList"
      border
      stripe
      size="small"
      v-loading="feeLoading"
      :empty-text="t('common.noData')"
    >
      <el-table-column :label="t('merchant.intention.deposit.feeName')" prop="itemName" min-width="120" />
      <el-table-column :label="t('merchant.intention.deposit.feeCode')" prop="itemCode" width="100" />
      <el-table-column :label="t('merchant.intention.deposit.calcType')" prop="calcType" width="100">
        <template #default="{ row }">
          {{ getCalcTypeLabel(row.calcType) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.deposit.defaultValue')" prop="defaultValue" width="120" align="right">
        <template #default="{ row }">
          <span v-if="row.defaultValue !== null && row.defaultValue !== undefined">
            {{ row.defaultValue }}
            <span v-if="row.calcType === 'PERCENT'">%</span>
            <span v-else-if="row.calcType === 'SQM_MONTHLY'">元/㎡/月</span>
            <span v-else-if="row.calcType === 'FIXED_MONTHLY'">元/月</span>
            <span v-else-if="row.calcType === 'FIXED_ONCE'">元</span>
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.remark')" prop="remark" min-width="150">
        <template #default="{ row }">
          <span>{{ row.remark || '-' }}</span>
        </template>
      </el-table-column>
    </el-table>

    <!-- 提示信息 -->
    <div class="tip-row">
      <Info :size="14" />
      <span>{{ t('merchant.intention.deposit.feeConfigTip') }}</span>
    </div>

    <!-- 收款记录区域 -->
    <div class="section-header" style="margin-top: 24px">
      <span class="section-title">{{ t('merchant.intention.deposit.paymentRecords') }}</span>
      <el-button type="primary" size="small" @click="handleAddPayment" v-hasPermi="['merchant:intention-deposit:add']">
        <Plus :size="14" style="margin-right: 4px" />
        {{ t('merchant.intention.deposit.receivePayment') }}
      </el-button>
    </div>

    <!-- 收款记录表格 -->
    <el-table
      :data="recordList"
      border
      stripe
      size="small"
      v-loading="recordLoading"
      :empty-text="t('common.noData')"
    >
      <el-table-column :label="t('merchant.intention.deposit.recordNo')" prop="recordNo" width="140" />
      <el-table-column :label="t('merchant.intention.deposit.feeName')" prop="feeItemName" min-width="100" />
      <el-table-column :label="t('merchant.intention.deposit.amount')" prop="amount" width="120" align="right">
        <template #default="{ row }">
          <span>¥{{ row.amount?.toFixed(2) || '0.00' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.deposit.paymentMethod')" prop="paymentMethod" width="100">
        <template #default="{ row }">
          {{ getPaymentMethodLabel(row.paymentMethod) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.intention.deposit.paymentTime')" prop="paymentTime" width="160" />
      <el-table-column :label="t('merchant.intention.deposit.recordStatus')" prop="status" width="100">
        <template #default="{ row }">
          <el-tag :type="getRecordStatusType(row.status)" size="small">
            {{ getRecordStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="160" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="handleViewRecord(row)">
            {{ t('common.detail') }}
          </el-button>
          <el-dropdown trigger="click" @command="(cmd) => handleRecordCommand(cmd, row)" v-if="row.status === 'RECEIVED'">
            <el-button type="info" link size="small">
              <MoreVertical :size="14" />
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="deduct">
                  <ArrowRightLeft :size="14" style="margin-right: 6px" />
                  {{ t('merchant.intention.deposit.deduct') }}
                </el-dropdown-item>
                <el-dropdown-item command="refund">
                  <RotateCcw :size="14" style="margin-right: 6px" />
                  {{ t('merchant.intention.deposit.refund') }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <!-- 收款统计 -->
    <div class="record-summary">
      <div class="summary-item">
        <span class="summary-label">{{ t('merchant.intention.deposit.receivedAmount') }}:</span>
        <span class="summary-value success">¥{{ receivedAmount.toFixed(2) }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">{{ t('merchant.intention.deposit.availableDeduct') }}:</span>
        <span class="summary-value">¥{{ availableDeduct.toFixed(2) }}</span>
      </div>
    </div>

    <!-- 录入收款弹窗 -->
    <el-dialog
      v-model="paymentDialogVisible"
      :title="t('merchant.intention.deposit.receivePayment')"
      width="500px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="paymentFormRef" :model="paymentForm" :rules="paymentRules" label-width="100px">
        <el-form-item :label="t('merchant.intention.deposit.feeItem')" prop="feeItemId">
          <el-select
            v-model="paymentForm.feeItemId"
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            :teleported="false"
          >
            <el-option
              v-for="item in feeList"
              :key="item.id"
              :label="item.itemName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.intention.deposit.amount')" prop="amount">
          <el-input-number
            v-model="paymentForm.amount"
            :min="0"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.intention.deposit.paymentMethod')" prop="paymentMethod">
          <el-select
            v-model="paymentForm.paymentMethod"
            :placeholder="t('common.selectPlaceholder')"
            style="width: 100%"
            :teleported="false"
          >
            <el-option :label="t('merchant.intention.deposit.cash')" value="CASH" />
            <el-option :label="t('merchant.intention.deposit.bankTransfer')" value="BANK_TRANSFER" />
            <el-option :label="t('merchant.intention.deposit.alipay')" value="ALIPAY" />
            <el-option :label="t('merchant.intention.deposit.wechat')" value="WECHAT" />
            <el-option :label="t('merchant.intention.deposit.check')" value="CHECK" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.intention.deposit.paymentTime')" prop="paymentTime">
          <el-date-picker
            v-model="paymentForm.paymentTime"
            type="datetime"
            :placeholder="t('common.selectPlaceholder')"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
            :teleported="false"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.intention.deposit.payee')" prop="payee">
          <el-input v-model="paymentForm.payee" :placeholder="t('common.inputPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input v-model="paymentForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="paymentDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleConfirmPayment" :loading="paymentSaving">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 抵扣弹窗 -->
    <el-dialog
      v-model="deductDialogVisible"
      :title="t('merchant.intention.deposit.deduct')"
      width="450px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="deductFormRef" :model="deductForm" :rules="deductRules" label-width="100px">
        <el-form-item :label="t('merchant.intention.deposit.availableAmount')">
          <span>¥{{ selectedRecord?.amount?.toFixed(2) || '0.00' }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.intention.deposit.deductAmount')" prop="deductAmount">
          <el-input-number
            v-model="deductForm.deductAmount"
            :min="0"
            :max="selectedRecord?.amount || 0"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('common.remark')" prop="remark">
          <el-input v-model="deductForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deductDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleConfirmDeduct" :loading="deductSaving">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 退款弹窗 -->
    <el-dialog
      v-model="refundDialogVisible"
      :title="t('merchant.intention.deposit.refund')"
      width="450px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="refundFormRef" :model="refundForm" :rules="refundRules" label-width="100px">
        <el-form-item :label="t('merchant.intention.deposit.refundableAmount')">
          <span>¥{{ selectedRecord?.amount?.toFixed(2) || '0.00' }}</span>
        </el-form-item>
        <el-form-item :label="t('merchant.intention.deposit.refundAmount')" prop="refundAmount">
          <el-input-number
            v-model="refundForm.refundAmount"
            :min="0"
            :max="selectedRecord?.amount || 0"
            :precision="2"
            :controls="false"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.intention.deposit.refundReason')" prop="refundReason">
          <el-input v-model="refundForm.refundReason" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundDialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleConfirmRefund" :loading="refundSaving">
          {{ t('common.confirm') }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 记录详情弹窗 -->
    <el-dialog
      v-model="recordDetailVisible"
      :title="t('merchant.intention.deposit.recordDetail')"
      width="550px"
      append-to-body
    >
      <el-descriptions :column="2" border size="small" v-if="selectedRecord">
        <el-descriptions-item :label="t('merchant.intention.deposit.recordNo')">
          {{ selectedRecord.recordNo }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.intention.deposit.recordStatus')">
          <el-tag :type="getRecordStatusType(selectedRecord.status)" size="small">
            {{ getRecordStatusLabel(selectedRecord.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.intention.deposit.feeName')">
          {{ selectedRecord.feeItemName }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.intention.deposit.amount')">
          ¥{{ selectedRecord.amount?.toFixed(2) || '0.00' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.intention.deposit.paymentMethod')">
          {{ getPaymentMethodLabel(selectedRecord.paymentMethod) }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.intention.deposit.paymentTime')">
          {{ selectedRecord.paymentTime }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.intention.deposit.payee')">
          {{ selectedRecord.payee || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('merchant.intention.deposit.deductedAmount')">
          ¥{{ selectedRecord.deductedAmount?.toFixed(2) || '0.00' }}
        </el-descriptions-item>
        <el-descriptions-item :label="t('common.remark')" :span="2">
          {{ selectedRecord.remark || '-' }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getActiveFeeItems } from '@/api/system/feeItem'
import {
  getRecordList,
  receivePayment,
  getAvailableDeduct,
  deductDeposit,
  applyRefund
} from '@/api/merchant/intentionDeposit'

const props = defineProps({
  intentionId: {
    type: [String, Number],
    required: true
  }
})

const { t } = useI18n()

// 费用项目相关（只读，从系统配置加载）
const feeLoading = ref(false)
const feeList = ref([])

// 收款记录相关
const recordLoading = ref(false)
const recordList = ref([])
const availableDeduct = ref(0)

// 弹窗相关
const paymentDialogVisible = ref(false)
const deductDialogVisible = ref(false)
const refundDialogVisible = ref(false)
const recordDetailVisible = ref(false)
const paymentSaving = ref(false)
const deductSaving = ref(false)
const refundSaving = ref(false)
const selectedRecord = ref(null)

// 表单引用
const paymentFormRef = ref(null)
const deductFormRef = ref(null)
const refundFormRef = ref(null)

// 收款表单
const initPaymentForm = () => ({
  feeItemId: null,
  amount: null,
  paymentMethod: 'BANK_TRANSFER',
  paymentTime: null,
  payee: '',
  remark: ''
})
const paymentForm = ref(initPaymentForm())
const paymentRules = computed(() => ({
  feeItemId: [{ required: true, message: t('common.selectRequired'), trigger: 'change' }],
  amount: [{ required: true, message: t('common.inputRequired'), trigger: 'blur' }],
  paymentMethod: [{ required: true, message: t('common.selectRequired'), trigger: 'change' }],
  paymentTime: [{ required: true, message: t('common.selectRequired'), trigger: 'change' }]
}))

// 抵扣表单
const deductForm = ref({ deductAmount: null, remark: '' })
const deductRules = computed(() => ({
  deductAmount: [{ required: true, message: t('common.inputRequired'), trigger: 'blur' }]
}))

// 退款表单
const refundForm = ref({ refundAmount: null, refundReason: '' })
const refundRules = computed(() => ({
  refundAmount: [{ required: true, message: t('common.inputRequired'), trigger: 'blur' }],
  refundReason: [{ required: true, message: t('common.inputRequired'), trigger: 'blur' }]
}))

// 计算属性
const receivedAmount = computed(() => {
  return recordList.value
    .filter(r => r.status === 'RECEIVED' || r.status === 'DEDUCTED')
    .reduce((sum, r) => sum + (r.amount || 0), 0)
})

// 加载费用项目（从系统配置只读加载意向金类别）
async function loadFeeConfig() {
  feeLoading.value = true
  try {
    const res = await getActiveFeeItems()
    // 只筛选"意向金/保证金"类别的费用项目
    const allItems = res.data || []
    feeList.value = allItems.filter(item => item.category === 'DEPOSIT')
  } catch (error) {
    console.error('Load fee config error:', error)
  } finally {
    feeLoading.value = false
  }
}

// 加载收款记录
async function loadPaymentRecords() {
  recordLoading.value = true
  try {
    const res = await getRecordList(props.intentionId)
    recordList.value = res.data || []

    // 获取可抵扣金额
    const deductRes = await getAvailableDeduct(props.intentionId)
    availableDeduct.value = deductRes.data || 0
  } catch (error) {
    console.error('Load payment records error:', error)
  } finally {
    recordLoading.value = false
  }
}

// 获取计费方式标签
function getCalcTypeLabel(calcType) {
  const map = {
    SQM_MONTHLY: t('merchant.intention.deposit.calcTypeSqMonthly'),
    FIXED_MONTHLY: t('merchant.intention.deposit.calcTypeFixedMonthly'),
    FIXED_ONCE: t('merchant.intention.deposit.calcTypeFixedOnce'),
    PERCENT: t('merchant.intention.deposit.calcTypePercent')
  }
  return map[calcType] || calcType || '-'
}

// 打开收款弹窗
function handleAddPayment() {
  paymentForm.value = initPaymentForm()
  paymentDialogVisible.value = true
}

// 确认收款
async function handleConfirmPayment() {
  try {
    await paymentFormRef.value.validate()
  } catch {
    return
  }

  paymentSaving.value = true
  try {
    await receivePayment({
      intentionId: props.intentionId,
      ...paymentForm.value
    })
    ElMessage.success(t('common.saveSuccess'))
    paymentDialogVisible.value = false
    loadPaymentRecords()
  } catch (error) {
    console.error('Receive payment error:', error)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    paymentSaving.value = false
  }
}

// 查看记录详情
function handleViewRecord(row) {
  selectedRecord.value = row
  recordDetailVisible.value = true
}

// 记录操作命令
function handleRecordCommand(command, row) {
  selectedRecord.value = row
  if (command === 'deduct') {
    deductForm.value = { deductAmount: null, remark: '' }
    deductDialogVisible.value = true
  } else if (command === 'refund') {
    refundForm.value = { refundAmount: null, refundReason: '' }
    refundDialogVisible.value = true
  }
}

// 确认抵扣
async function handleConfirmDeduct() {
  try {
    await deductFormRef.value.validate()
  } catch {
    return
  }

  deductSaving.value = true
  try {
    await deductDeposit(selectedRecord.value.id, {
      deductAmount: deductForm.value.deductAmount,
      remark: deductForm.value.remark
    })
    ElMessage.success(t('common.saveSuccess'))
    deductDialogVisible.value = false
    loadPaymentRecords()
  } catch (error) {
    console.error('Deduct error:', error)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    deductSaving.value = false
  }
}

// 确认退款
async function handleConfirmRefund() {
  try {
    await refundFormRef.value.validate()
  } catch {
    return
  }

  refundSaving.value = true
  try {
    await applyRefund(selectedRecord.value.id, {
      refundAmount: refundForm.value.refundAmount,
      refundReason: refundForm.value.refundReason
    })
    ElMessage.success(t('merchant.intention.deposit.refundApplied'))
    refundDialogVisible.value = false
    loadPaymentRecords()
  } catch (error) {
    console.error('Refund error:', error)
    ElMessage.error(t('common.saveFailed'))
  } finally {
    refundSaving.value = false
  }
}

// 辅助函数
function getPaymentMethodLabel(method) {
  const map = {
    CASH: t('merchant.intention.deposit.cash'),
    BANK_TRANSFER: t('merchant.intention.deposit.bankTransfer'),
    ALIPAY: t('merchant.intention.deposit.alipay'),
    WECHAT: t('merchant.intention.deposit.wechat'),
    CHECK: t('merchant.intention.deposit.check')
  }
  return map[method] || method || '-'
}

function getRecordStatusLabel(status) {
  const map = {
    PENDING: t('merchant.intention.deposit.statusPending'),
    RECEIVED: t('merchant.intention.deposit.statusReceived'),
    DEDUCTED: t('merchant.intention.deposit.statusDeducted'),
    REFUND_PENDING: t('merchant.intention.deposit.statusRefundPending'),
    REFUNDED: t('merchant.intention.deposit.statusRefunded')
  }
  return map[status] || status || '-'
}

function getRecordStatusType(status) {
  const map = {
    PENDING: 'info',
    RECEIVED: 'success',
    DEDUCTED: 'primary',
    REFUND_PENDING: 'warning',
    REFUNDED: 'danger'
  }
  return map[status] || 'info'
}

// 监听 intentionId 变化
watch(() => props.intentionId, (newVal) => {
  if (newVal) {
    loadFeeConfig()
    loadPaymentRecords()
  }
}, { immediate: true })

onMounted(() => {
  if (props.intentionId) {
    loadFeeConfig()
    loadPaymentRecords()
  }
})
</script>

<style scoped>
.deposit-panel {
  padding: 16px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.tip-row {
  margin-top: 12px;
  padding: 8px 12px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.record-summary {
  margin-top: 12px;
  padding: 12px 16px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
  display: flex;
  gap: 32px;
}

.summary-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.summary-label {
  color: var(--el-text-color-regular);
}

.summary-value {
  font-weight: 600;
  color: var(--el-color-primary);
}

.summary-value.success {
  color: var(--el-color-success);
}
</style>
