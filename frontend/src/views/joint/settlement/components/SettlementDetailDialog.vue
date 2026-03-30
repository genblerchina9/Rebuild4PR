<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('joint.settlement.detailTitle')"
    width="1100px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <!-- 基本信息 -->
    <div class="detail-header">
      <div class="detail-header-left">
        <span class="detail-title">{{ t('joint.settlement.detailTitle') }} {{ detail.settlementNo || '' }}</span>
        <el-tag :type="getStatusType(detail.status).type" size="small">{{ getStatusType(detail.status).label }}</el-tag>
      </div>
    </div>

    <el-descriptions :column="4" border size="small" class="mt-16">
      <el-descriptions-item :label="t('joint.settlement.contractNo')">{{ detail.contractNo || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.merchantName')">{{ detail.merchantName || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.shopNames')">{{ detail.shopNames || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.settlementMonth')">{{ detail.settlementMonth || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.contract.settlementModeLabel')">
        <el-tag size="small">{{ getSettlementModeLabel(detail.settlementMode) }}</el-tag>
      </el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.createTime')">{{ detail.createTime || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.payTime')">{{ detail.payTime || '-' }}</el-descriptions-item>
    </el-descriptions>

    <!-- 销售数据明细 -->
    <div class="calculation-card mt-16">
      <div class="card-title">{{ t('joint.settlement.salesDetail') }}</div>
      <el-table :data="detail.salesDetails || []" border size="small" show-summary :summary-method="getSalesSummary">
        <el-table-column :label="t('joint.settlement.paymentMethod')" prop="paymentMethod" width="120" />
        <el-table-column :label="t('joint.settlement.salesAmount')" prop="salesAmount" width="130" align="right">
          <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.salesRatio')" prop="salesRatio" width="90" align="center">
          <template #default="{ row }">{{ row.salesRatio != null ? row.salesRatio + '%' : '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.feeRate')" prop="feeRate" width="100" align="center">
          <template #default="{ row }">{{ row.feeRate != null ? row.feeRate + '%' : '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.feeAmount')" prop="feeAmount" width="130" align="right">
          <template #default="{ row }">{{ formatMoney(row.feeAmount) }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.netSales')" prop="netSales" align="right">
          <template #default="{ row }">{{ formatMoney(row.netSales) }}</template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 分成计算 -->
    <div class="calculation-card mt-16">
      <div class="card-title">{{ t('joint.settlement.calcTitle') }}</div>
      <div class="calc-row">
        <span class="label">{{ t('joint.settlement.guaranteeSales') }}</span>
        <span class="value">{{ formatMoney(detail.guaranteeAmount) }}</span>
        <span class="calc-formula">{{ t('joint.settlement.guaranteeSales') }}</span>
      </div>
      <div class="calc-row">
        <span class="label">{{ t('joint.settlement.actualSales') }}</span>
        <span class="value">{{ formatMoney(detail.totalSales) }}</span>
        <span class="calc-formula">{{ t('joint.settlement.actualSales') }}</span>
      </div>
      <div class="calc-row">
        <span class="label">{{ t('joint.settlement.isMet') }}</span>
        <span class="value" :style="{ color: detail.guaranteeMet ? 'var(--el-color-success)' : 'var(--el-color-danger)' }">
          {{ detail.guaranteeMet ? t('joint.settlement.metYes') : t('joint.settlement.metNo') }}
        </span>
        <span class="calc-formula">{{ t('joint.settlement.metFormula') }}</span>
      </div>
      <hr class="calc-divider" />
      <div class="calc-row">
        <span class="label">{{ t('joint.settlement.baseCommission') }}</span>
        <span class="value">{{ formatMoney(detail.baseCommission) }}</span>
        <span class="calc-formula">{{ formatMoney(detail.guaranteeAmount) }} x {{ detail.appliedRate || 0 }}%</span>
      </div>
      <div class="calc-row" v-if="detail.excessCommission > 0">
        <span class="label">{{ t('joint.settlement.excessSales') }}</span>
        <span class="value">{{ formatMoney(detail.salesShortfall) }}</span>
        <span class="calc-formula">{{ formatMoney(detail.totalSales) }} - {{ formatMoney(detail.guaranteeAmount) }}</span>
      </div>
      <div class="calc-row" v-if="detail.excessCommission > 0">
        <span class="label">{{ t('joint.settlement.excessCommission') }}</span>
        <span class="value">{{ formatMoney(detail.excessCommission) }}</span>
        <span class="calc-formula">{{ t('joint.settlement.excessRate') }}</span>
      </div>
      <hr class="calc-divider" />
      <div class="calc-row">
        <span class="label">{{ t('joint.settlement.totalCommissionLabel') }}</span>
        <span class="value">{{ formatMoney(detail.totalCommission) }}</span>
        <span class="calc-formula">{{ formatMoney(detail.baseCommission) }} + {{ formatMoney(detail.excessCommission) }}</span>
      </div>
      <div class="calc-row warning" v-if="detail.paymentFee > 0">
        <span class="label">{{ t('joint.settlement.feeDeduction') }}</span>
        <span class="value fee-warning">-{{ formatMoney(detail.paymentFee) }}</span>
        <span class="calc-formula">{{ t('joint.settlement.feeDeduction') }}</span>
      </div>
      <div class="calc-row" v-if="detail.adjustmentAmount && detail.adjustmentAmount !== 0">
        <span class="label">{{ t('joint.settlement.adjustAmount') }}</span>
        <span class="value" :style="{ color: detail.adjustmentAmount > 0 ? 'var(--el-color-success)' : 'var(--el-color-danger)' }">
          {{ detail.adjustmentAmount > 0 ? '+' : '' }}{{ formatMoney(detail.adjustmentAmount) }}
        </span>
        <span class="calc-formula">{{ detail.adjustRemark || t('joint.settlement.adjustReason') }}</span>
      </div>
      <div class="calc-row highlight">
        <span class="label"><strong>{{ t('joint.settlement.payableMerchant') }}</strong></span>
        <span class="value"><strong>{{ formatMoney(detail.payableAmount) }}</strong></span>
        <span class="calc-formula">{{ t('joint.settlement.formulaBase') }}</span>
      </div>
    </div>

    <!-- 清算操作表单 (仅CONFIRMED状态显示) -->
    <div v-if="detail.status === 'CONFIRMED'" class="settle-form mt-16">
      <div class="card-title">{{ t('joint.settlement.settleAction') }}</div>
      <el-form :model="settleForm" label-width="100px" size="default">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item :label="t('joint.settlement.adjustAmountLabel')">
              <el-input-number v-model="settleForm.adjustmentAmount" :precision="2" :controls="false" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="16">
            <el-form-item :label="t('joint.settlement.adjustRemarkLabel')">
              <el-input v-model="settleForm.remark" :placeholder="t('joint.settlement.adjustRemarkPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </div>

    <!-- 操作按钮 -->
    <template #footer>
      <el-button @click="handleClose">{{ t('joint.settlement.close') }}</el-button>
      <el-button v-if="detail.status === 'DRAFT'" type="primary" @click="handleConfirm" v-hasPermi="['joint:settlement:confirm']">{{ t('joint.settlement.confirm') }}</el-button>
      <el-button v-if="detail.status === 'CONFIRMED'" type="success" @click="handleSettle" v-hasPermi="['joint:settlement:settle']">{{ t('joint.settlement.executeSettle') }}</el-button>
      <el-button v-if="detail.status === 'SETTLED'" type="warning" @click="handlePay" v-hasPermi="['joint:settlement:pay']">{{ t('joint.settlement.confirmPay') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getSettlementDetail, confirmSettlement, executeSettlement, markAsPaid } from '@/api/joint/settlement'

const { t } = useI18n()
const emit = defineEmits(['refresh'])

const dialogVisible = ref(false)
const detail = ref({})
const settleForm = reactive({
  adjustmentAmount: 0,
  remark: ''
})

const open = async (id) => {
  try {
    const res = await getSettlementDetail(id)
    detail.value = res.data || {}
    settleForm.adjustmentAmount = 0
    settleForm.remark = ''
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error(t('joint.settlement.loadDetailFailed'))
  }
}

const handleClose = () => {
  dialogVisible.value = false
}

const handleConfirm = async () => {
  try {
    await confirmSettlement(detail.value.id)
    ElMessage.success(t('joint.settlement.confirmSuccess'))
    detail.value.status = 'CONFIRMED'
    emit('refresh')
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.confirmFailed'))
  }
}

const handleSettle = async () => {
  try {
    await executeSettlement(detail.value.id, {
      adjustmentAmount: settleForm.adjustmentAmount,
      remark: settleForm.remark
    })
    ElMessage.success(t('joint.settlement.settleSuccess'))
    // Reload detail
    const res = await getSettlementDetail(detail.value.id)
    detail.value = res.data || {}
    emit('refresh')
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.settleFailed'))
  }
}

const handlePay = async () => {
  try {
    await markAsPaid(detail.value.id, {
      paymentVoucher: '线下支付'
    })
    ElMessage.success(t('joint.settlement.confirmPaySuccess'))
    detail.value.status = 'PAID'
    emit('refresh')
  } catch (error) {
    ElMessage.error(error?.message || t('joint.settlement.payFailed'))
  }
}

// 销售明细合计行
const getSalesSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = t('joint.settlement.total')
      return
    }
    const prop = column.property
    if (['salesAmount', 'feeAmount', 'netSales'].includes(prop)) {
      const values = data.map(item => Number(item[prop]))
      const total = values.reduce((prev, curr) => isNaN(curr) ? prev : prev + curr, 0)
      sums[index] = formatMoney(total)
    } else if (prop === 'salesRatio') {
      const values = data.map(item => Number(item[prop]))
      const total = values.reduce((prev, curr) => isNaN(curr) ? prev : prev + curr, 0)
      sums[index] = total > 0 ? total + '%' : '-'
    } else {
      sums[index] = ''
    }
  })
  return sums
}

const formatMoney = (value) => {
  if (value === null || value === undefined) return '-'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const getStatusType = (status) => {
  const map = {
    DRAFT: { type: 'info', label: t('joint.settlement.statusDraft') },
    CONFIRMED: { type: 'warning', label: t('joint.settlement.statusConfirmed') },
    SETTLED: { type: 'success', label: t('joint.settlement.statusSettled') },
    PAID: { type: 'success', label: t('joint.settlement.statusPaid') }
  }
  return map[status] || { type: 'info', label: status || '-' }
}

const getSettlementModeLabel = (mode) => {
  const map = {
    COMMISSION: t('joint.contract.modeCommission'),
    SALES_GUARANTEE: t('joint.contract.modeSalesGuarantee'),
    GROSS_PROFIT_GUARANTEE: t('joint.contract.modeGrossProfit')
  }
  return map[mode] || mode || '-'
}

defineExpose({ open })
</script>

<style lang="scss" scoped>
.mt-16 {
  margin-top: 16px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .detail-header-left {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .detail-title {
    font-size: 16px;
    font-weight: 600;
  }
}

.calculation-card {
  background: var(--bg-muted);
  border-radius: 8px;
  padding: 16px;

  .card-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px solid var(--border-light);
  }
}

.calc-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  font-size: 13px;

  .label {
    color: var(--text-secondary);
    min-width: 80px;
  }

  .value {
    color: var(--text-primary);
    font-weight: 500;
  }

  .calc-formula {
    color: var(--text-placeholder);
    font-size: 12px;
    margin-left: auto;
    max-width: 200px;
    text-align: right;
  }

  &.highlight {
    background: var(--el-color-primary-light-9);
    margin: 0 -16px;
    padding: 12px 16px;
    border-radius: 4px;

    .value {
      color: var(--el-color-primary);
      font-size: 16px;
    }
  }

  &.warning .fee-warning {
    color: var(--el-color-warning);
  }
}

.calc-divider {
  border: none;
  border-top: 1px dashed var(--border-light);
  margin: 12px 0;
}

.settle-form {
  .card-title {
    font-size: 14px;
    font-weight: 600;
    margin-bottom: 12px;
  }
}
</style>
