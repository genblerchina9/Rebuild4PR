<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('joint.settlement.detailTitle')"
    width="1200px"
    append-to-body
    :close-on-click-modal="false"
    class="settlement-detail-dialog"
    @close="handleClose"
  >
    <!-- 基本信息 -->
    <div class="detail-header">
      <div class="detail-header-left">
        <span class="detail-title">{{ detail.settlementNo || '' }}</span>
        <el-tag :type="getStatusType(detail.status).type" size="small">{{ getStatusType(detail.status).label }}</el-tag>
      </div>
    </div>

    <el-descriptions :column="4" border size="small" class="mt-12">
      <el-descriptions-item :label="t('joint.settlement.contractNo')">{{ detail.contractNo || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.merchantName')">{{ detail.merchantName || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.shopNames')">{{ detail.shopNames || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.settlementMonth')">{{ detail.settlementMonth || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.contract.settlementModeLabel')">
        <el-tag size="small">{{ getSettlementModeLabel(detail.settlementMode) }}</el-tag>
      </el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.createTime')">{{ detail.createTime || '-' }}</el-descriptions-item>
      <el-descriptions-item :label="t('joint.settlement.payTime')">{{ detail.paymentTime || '-' }}</el-descriptions-item>
    </el-descriptions>

    <!-- 金额汇总条 -->
    <div class="summary-bar mt-12">
      <div class="summary-item">
        <span class="summary-label">{{ t('joint.settlement.totalSales') }}</span>
        <span class="summary-value">{{ formatMoney(detail.totalSales) }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">{{ t('joint.settlement.totalGuarantee') }}</span>
        <span class="summary-value">{{ formatMoney(detail.guaranteeAmount) }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">{{ t('joint.settlement.totalCommissionAmount') }}</span>
        <span class="summary-value">{{ formatMoney(detail.totalCommission) }}</span>
      </div>
      <div class="summary-item">
        <span class="summary-label">{{ t('joint.settlement.totalFeeAmount') }}</span>
        <span class="summary-value">{{ formatMoney(totalFeeAmount) }}</span>
      </div>
      <div class="summary-item highlight">
        <span class="summary-label">{{ t('joint.settlement.totalPayable') }}</span>
        <span class="summary-value">{{ formatMoney(detail.payableAmount) }}</span>
      </div>
    </div>

    <!-- 商品销售明细 -->
    <div class="section-card mt-12">
      <div class="section-title">{{ t('joint.settlement.productSalesDetail') }}</div>
      <el-table
        v-if="(detail.items || []).length > 0"
        :data="detail.items || []"
        border
        size="small"
        show-summary
        :summary-method="getItemSummary"
        max-height="320"
      >
        <el-table-column :label="t('joint.settlement.productCode')" prop="productCode" width="120" show-overflow-tooltip />
        <el-table-column :label="t('joint.settlement.productName')" prop="productName" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('joint.settlement.salesDept')" prop="salesDept" width="100" show-overflow-tooltip />
        <el-table-column :label="t('joint.settlement.salesQuantity')" prop="salesQuantity" width="70" align="right" />
        <el-table-column :label="t('joint.settlement.salesAmountLabel')" prop="salesAmount" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.salesAmount) }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.discountAmount')" prop="discountAmount" width="100" align="right">
          <template #default="{ row }">{{ formatMoney(row.discountAmount) }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.couponAmount')" prop="couponAmount" width="90" align="right">
          <template #default="{ row }">{{ formatMoney(row.couponAmount) }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.commissionRate')" prop="commissionRate" width="80" align="center">
          <template #default="{ row }">{{ row.commissionRate != null ? row.commissionRate + '%' : '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.taxedSettlement')" prop="taxedSettlement" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.taxedSettlement) }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.taxRate')" prop="taxRate" width="70" align="center">
          <template #default="{ row }">{{ row.taxRate != null ? row.taxRate + '%' : '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.taxAmount')" prop="taxAmount" width="90" align="right">
          <template #default="{ row }">{{ formatMoney(row.taxAmount) }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.untaxedSettlement')" prop="untaxedSettlement" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.untaxedSettlement) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-else :description="t('joint.settlement.noProductData')" :image-size="40" />
    </div>

    <!-- 费用明细 -->
    <div class="section-card mt-12">
      <div class="section-title">{{ t('joint.settlement.feeDetail') }}</div>
      <el-table
        v-if="(detail.fees || []).length > 0"
        :data="detail.fees || []"
        border
        size="small"
        show-summary
        :summary-method="getFeeSummary"
      >
        <el-table-column :label="t('joint.settlement.feeItemName')" prop="feeItemName" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('joint.settlement.feeAttribute')" prop="feeAttribute" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.feeAttribute === 'COST' ? 'warning' : 'success'" size="small">
              {{ row.feeAttribute === 'COST' ? t('joint.settlement.feeAttributeCost') : t('joint.settlement.feeAttributeFee') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.collectionMethod')" prop="collectionMethod" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.collectionMethod === 'CASH' ? '' : 'primary'" size="small">
              {{ row.collectionMethod === 'CASH' ? t('joint.settlement.collectionMethodCash') : t('joint.settlement.collectionMethodDeduct') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="feeDescription" :label="t('joint.settlement.adjustRemark')" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.feeDescription || '-' }}</template>
        </el-table-column>
        <el-table-column :label="t('joint.settlement.feeAmountLabel')" prop="amount" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-else :description="t('joint.settlement.noFeeData')" :image-size="40" />
    </div>

    <!-- 开票信息 -->
    <div v-if="detail.invoiceSummary" class="invoice-bar mt-12">
      <div class="invoice-item">
        <span class="invoice-label">{{ t('joint.settlement.merchantInvoiceAmount') }}</span>
        <span class="invoice-value">{{ formatMoney(detail.invoiceSummary.merchantInvoiceAmount) }}</span>
      </div>
      <div class="invoice-item">
        <span class="invoice-label">{{ t('joint.settlement.mallInvoiceAmount') }}</span>
        <span class="invoice-value">{{ formatMoney(detail.invoiceSummary.mallInvoiceAmount) }}</span>
      </div>
      <div class="invoice-item">
        <span class="invoice-label">{{ t('joint.settlement.cashPaymentTotal') }}</span>
        <span class="invoice-value">{{ formatMoney(detail.invoiceSummary.cashPaymentTotal) }}</span>
      </div>
    </div>

    <!-- 清算操作表单 (仅CONFIRMED状态显示) -->
    <div v-if="detail.status === 'CONFIRMED'" class="settle-form mt-12">
      <div class="section-title">{{ t('joint.settlement.settleAction') }}</div>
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
import { ref, reactive, computed } from 'vue'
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

// 费用合计
const totalFeeAmount = computed(() => {
  const fees = detail.value.fees || []
  return fees.reduce((sum, f) => sum + (Number(f.amount) || 0), 0)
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

// 商品明细合计行
const getItemSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = t('joint.settlement.total')
      return
    }
    const prop = column.property
    if (['salesAmount', 'discountAmount', 'couponAmount', 'taxedSettlement', 'taxAmount', 'untaxedSettlement'].includes(prop)) {
      const values = data.map(item => Number(item[prop]))
      const total = values.reduce((prev, curr) => isNaN(curr) ? prev : prev + curr, 0)
      sums[index] = formatMoney(total)
    } else if (prop === 'salesQuantity') {
      const values = data.map(item => Number(item[prop]))
      const total = values.reduce((prev, curr) => isNaN(curr) ? prev : prev + curr, 0)
      sums[index] = total
    } else {
      sums[index] = ''
    }
  })
  return sums
}

// 费用明细合计行
const getFeeSummary = ({ columns, data }) => {
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = t('joint.settlement.total')
      return
    }
    if (column.property === 'amount') {
      const values = data.map(item => Number(item.amount))
      const total = values.reduce((prev, curr) => isNaN(curr) ? prev : prev + curr, 0)
      sums[index] = formatMoney(total)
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
.mt-12 { margin-top: 12px; }

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;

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

.summary-bar {
  display: flex;
  gap: 0;
  background: var(--bg-muted);
  border-radius: 8px;
  overflow: hidden;

  .summary-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 12px 8px;
    border-right: 1px solid var(--border-light);

    &:last-child { border-right: none; }

    &.highlight {
      background: var(--el-color-primary-light-9);
      .summary-value { color: var(--el-color-primary); font-size: 18px; }
    }

    .summary-label {
      font-size: 12px;
      color: var(--text-secondary);
      margin-bottom: 4px;
    }

    .summary-value {
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }
}

.section-card {
  background: var(--bg-muted);
  border-radius: 8px;
  padding: 12px;

  .section-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    margin-bottom: 8px;
  }
}

.invoice-bar {
  display: flex;
  gap: 0;
  background: #fdf6ec;
  border: 1px solid #f5dab1;
  border-radius: 8px;
  overflow: hidden;

  .invoice-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 10px 8px;
    border-right: 1px solid #f5dab1;

    &:last-child { border-right: none; }

    .invoice-label {
      font-size: 12px;
      color: #b8860b;
      margin-bottom: 2px;
    }

    .invoice-value {
      font-size: 15px;
      font-weight: 600;
      color: #8b6914;
    }
  }
}

.settle-form {
  .section-title {
    font-size: 14px;
    font-weight: 600;
    margin-bottom: 12px;
  }
}
</style>
