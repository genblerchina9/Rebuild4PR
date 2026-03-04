<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.billing.billDetail')"
    width="800px"
    top="5vh"
    :close-on-click-modal="false"
    destroy-on-close
    class="bill-detail-dialog"
  >
    <div id="billPrintArea">
      <!-- 账单基本信息 -->
      <el-card shadow="never" class="info-card">
        <template #header>
          <span class="card-title">{{ t('merchant.billing.basicInfoSection') }}</span>
        </template>
        <el-descriptions :column="2" border size="default">
          <el-descriptions-item :label="t('merchant.billing.billNo')">
            <span v-if="bill?.billNo" class="bill-no">{{ bill.billNo }}</span>
            <el-tag v-else type="info" size="small">{{ t('merchant.billing.planTag') }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.contractNo')">
            {{ bill?.contractNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.merchantName')">
            {{ bill?.merchantName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.assetName')">
            {{ bill?.assetName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.periodNum')">
            {{ bill?.periodNum || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.periodRange')">
            {{ bill?.periodStart }} ~ {{ bill?.periodEnd }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.paymentPlan.billDate')">
            {{ bill?.billDate || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.dueDate')">
            {{ bill?.dueDate || '-' }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.planAmount')">
            <span class="amount">{{ formatMoney(bill?.planAmount) }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.paidAmount')">
            <span class="amount text-success">{{ formatMoney(bill?.paidAmount || 0) }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.lateFee')">
            <span v-if="bill?.lateFeeAmount > 0" class="amount text-warning">
              {{ formatMoney(bill.lateFeeAmount) }}
            </span>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.overdueDays')">
            <el-tag v-if="bill?.overdueDays > 0" type="danger" size="small">
              {{ bill.overdueDays }}{{ t('merchant.paymentPlan.days') }}
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.status')">
            <el-tag :type="getStatusType(bill?.status)" size="small">
              {{ getStatusLabel(bill?.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item :label="t('merchant.billing.feeSource')">
            {{ getFeeSourceLabel(bill?.feeSource) }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('common.remark')" :span="2">
            {{ bill?.remark || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 关联费用明细 -->
      <el-card shadow="never" class="fee-card">
        <template #header>
          <div class="fee-card-header">
            <span class="card-title">{{ t('merchant.billing.monthlyFeeSection') }}</span>
            <el-button
              v-if="canAddFee"
              type="primary"
              size="small"
              class="no-print"
              @click="handleAddFee"
            >
              <Icon name="Plus" :size="14" />
              {{ t('merchant.billing.addFee') }}
            </el-button>
          </div>
        </template>
        <el-table
          v-loading="feeLoading"
          :data="feeList"
          border
          stripe
          size="small"
          show-summary
          :summary-method="getSummary"
          :empty-text="t('merchant.billing.noFeeData')"
        >
          <el-table-column :label="t('merchant.billing.yearMonth')" prop="yearMonth" width="90" align="center" />
          <el-table-column :label="t('merchant.billing.feeItemName')" prop="feeItemName" min-width="120" />
          <el-table-column :label="t('merchant.billing.feeType')" prop="feeType" width="80" align="center">
            <template #default="{ row }">
              {{ getFeeTypeLabel(row.feeType) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.billing.feeSource')" prop="feeSource" width="80" align="center">
            <template #default="{ row }">
              {{ getFeeSourceLabel(row.feeSource) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.billing.originalAmount')" prop="originalAmount" width="100" align="right">
            <template #default="{ row }">
              {{ formatMoney(row.originalAmount) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.billing.actualAmount')" prop="actualAmount" width="100" align="right">
            <template #default="{ row }">
              <span class="amount">{{ formatMoney(row.actualAmount) }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('merchant.billing.isFreeLabel')" prop="isFree" width="60" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.isFree === 1" type="info" size="small">{{ t('common.yes') }}</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>

    <template #footer>
      <div class="dialog-footer no-print">
        <el-button @click="handlePrint">
          <Icon name="Printer" :size="14" />
          {{ t('merchant.billing.printSingle') }}
        </el-button>
        <el-button @click="dialogVisible = false">{{ t('common.close') }}</el-button>
      </div>
    </template>
  </el-dialog>

  <!-- 缴费通知单打印预览 -->
  <PrintPreviewDialog
    v-model:visible="printDialogVisible"
    title="缴费通知单"
  >
    <HiprintRenderer
      v-if="printDialogVisible && bill && billPrint.hasCustomTemplate.value"
      :template-json="billPrint.customTemplate.value"
      :print-data="billPrintData"
    />
    <BillPrintTemplate
      v-else-if="printDialogVisible && bill"
      :bill="bill"
      :fees="feeList"
    />
  </PrintPreviewDialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { getFeesByBillId } from '@/api/merchant/contractMonthlyFee'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import BillPrintTemplate from '@/components/PrintPreview/templates/BillPrintTemplate.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  bill: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'add-fee'])

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

const feeLoading = ref(false)
const feeList = ref([])

const canAddFee = computed(() => {
  return props.bill?.billNo && props.bill?.status !== 'PAID'
})

// 加载费用明细（按账单ID查询所有关联费用，包括手动录入的）
const loadFees = async () => {
  if (!props.bill?.id) {
    feeList.value = []
    return
  }
  feeLoading.value = true
  try {
    const res = await getFeesByBillId(props.bill.id)
    if (res.code === 200) {
      feeList.value = res.data || []
    }
  } catch (error) {
    console.error('Load fees failed:', error)
  } finally {
    feeLoading.value = false
  }
}

watch(() => props.visible, (val) => {
  if (val && props.bill) {
    loadFees()
  } else {
    feeList.value = []
  }
})

// 刷新费用列表（供外部调用）
const refreshFees = () => {
  loadFees()
}

const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const getStatusType = (status) => {
  const types = { PLAN: '', PENDING: 'info', PAID: 'success', PARTIAL: 'warning', OVERDUE: 'danger' }
  return types[status] ?? 'info'
}

const getStatusLabel = (status) => {
  const keyMap = {
    PLAN: 'merchant.billing.statusPlan',
    PENDING: 'merchant.billing.statusPending',
    PAID: 'merchant.billing.statusPaid',
    PARTIAL: 'merchant.billing.statusPartial',
    OVERDUE: 'merchant.billing.statusOverdue'
  }
  return keyMap[status] ? t(keyMap[status]) : status || '-'
}

const getFeeSourceLabel = (source) => {
  const keyMap = {
    CONTRACT: 'merchant.billing.feeSourceContract',
    MANUAL: 'merchant.billing.feeSourceManual',
    PLAN: 'merchant.billing.feeSourcePlan'
  }
  return keyMap[source] ? t(keyMap[source]) : source || '-'
}

const getFeeTypeLabel = (type) => {
  const keyMap = {
    NORMAL: 'merchant.contract.monthlyFee.feeTypeNormal',
    ADJUST: 'merchant.contract.monthlyFee.feeTypeAdjust',
    REDUCE: 'merchant.contract.monthlyFee.feeTypeReduce',
    SUPPLEMENT: 'merchant.contract.monthlyFee.feeTypeSupplement'
  }
  return keyMap[type] ? t(keyMap[type]) : type || '-'
}

const getSummary = ({ columns, data }) => {
  return columns.map((column, index) => {
    if (index === 0) return t('common.total')
    if (['originalAmount', 'actualAmount'].includes(column.property)) {
      const total = data.reduce((sum, row) => sum + Number(row[column.property] || 0), 0)
      return formatMoney(total)
    }
    return ''
  })
}

const handleAddFee = () => {
  emit('add-fee', props.bill)
}

const printDialogVisible = ref(false)
const billPrint = usePrintTemplate('BILL')
const billPrintData = ref({})

const handlePrint = async () => {
  await billPrint.loadCustomTemplate()
  if (billPrint.hasCustomTemplate.value) {
    billPrintData.value = billPrint.mapData(props.bill, feeList.value)
  }
  printDialogVisible.value = true
}

defineExpose({ refreshFees })
</script>

<style lang="scss">
.bill-detail-dialog {
  .el-dialog__body {
    max-height: 70vh;
    overflow-y: auto;
    padding-top: 12px;
    padding-bottom: 12px;
  }
}
</style>

<style lang="scss" scoped>
.info-card {
  margin-bottom: 16px;
}

.fee-card {
  .fee-card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
}

.card-title {
  font-weight: 600;
  font-size: 14px;
}

.bill-no {
  font-family: monospace;
}

.amount {
  font-weight: 500;
}

.text-success {
  color: #16a34a;
}

.text-warning {
  color: #d97706;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
