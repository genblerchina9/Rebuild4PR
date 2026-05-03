<template>
  <el-dialog
    v-model="dialogVisible"
    :title="t('merchant.billing.billDetail')"
    width="1000px"
    top="5vh"
    :close-on-click-modal="false"
    destroy-on-close
    class="bill-detail-dialog"
  >
    <!-- 三列布局 -->
    <div class="three-column-layout">
      <!-- 第一列 - 基本信息 -->
      <div class="column">
        <div class="card">
          <div class="card-header">
            <span class="card-title">
              <Icon name="FileText" :size="14" />
              基本信息
            </span>
          </div>
          <div class="card-body">
            <div class="info-list">
              <div class="info-item">
                <span class="info-label">账单编号</span>
                <span class="info-value highlight">{{ bill?.billNo || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">合同编号</span>
                <span class="info-value">{{ bill?.contractNo || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">商户名称</span>
                <span class="info-value">{{ bill?.merchantName || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">资产位置</span>
                <span class="info-value">{{ bill?.assetName || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">期数</span>
                <span class="info-value">{{ bill?.periodNum ? `第 ${bill.periodNum} 期` : '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">费用来源</span>
                <span class="info-value">{{ getFeeSourceLabel(bill?.feeSource) }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">收费主体</span>
                <span class="info-value">{{ bill?.signCompanyName || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">账单状态</span>
                <span class="info-value">
                  <el-tag :type="getStatusType(bill?.status)" size="small">
                    {{ getStatusLabel(bill?.status) }}
                  </el-tag>
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 第二列 - 金额明细 -->
      <div class="column">
        <div class="card" style="height: 100%; display: flex; flex-direction: column;">
          <div class="card-header">
            <span class="card-title">
              <Icon name="DollarSign" :size="14" />
              金额明细
            </span>
          </div>
          <div class="card-body" style="flex: 1; overflow-y: auto;">
            <!-- 金额概览 -->
            <div class="amount-overview">
              <div class="amount-main">
                <div class="amount-label">应收金额</div>
                <div class="amount-value">
                  <small>¥</small> {{ formatMoney(bill?.planAmount) }}
                </div>
              </div>
              <div class="amount-sub">
                <div class="amount-sub-item">
                  <div class="label">已收金额</div>
                  <div class="value success">¥ {{ formatMoney(bill?.paidAmount || 0) }}</div>
                </div>
                <div class="amount-sub-item">
                  <div class="label">滞纳金</div>
                  <div class="value warning">¥ {{ formatMoney(bill?.lateFeeAmount || 0) }}</div>
                </div>
                <div class="amount-sub-item">
                  <div class="label">欠款金额</div>
                  <div class="value danger">¥ {{ formatMoney((bill?.planAmount || 0) - (bill?.paidAmount || 0)) }}</div>
                </div>
              </div>
            </div>

            <!-- 费用明细表格 -->
            <div class="fee-table-title">
              <Icon name="List" :size="12" />
              费用明细
            </div>
            <div class="fee-table-wrapper">
              <table class="fee-table">
                <thead>
                  <tr>
                    <th class="text-center">编码</th>
                    <th>费用项目</th>
                    <th class="text-center">月份</th>
                    <th class="text-right">应收金额</th>
                    <th class="text-right">已收金额</th>
                    <th class="text-right">未收金额</th>
                    <th>计费标准</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="fee in feeList" :key="fee.id">
                    <td class="text-center fee-code-cell">{{ fee.feeItemCode || '-' }}</td>
                    <td>{{ fee.feeItemName }}</td>
                    <td class="text-center">{{ fee.yearMonth }}</td>
                    <td class="text-right amount-cell">¥ {{ formatMoney(fee.actualAmount) }}</td>
                    <td class="text-right amount-cell success">¥ {{ formatMoney(fee.paidAmount) }}</td>
                    <td class="text-right amount-cell" :class="{ danger: (fee.actualAmount || 0) - (fee.paidAmount || 0) > 0 }">¥ {{ formatMoney((fee.actualAmount || 0) - (fee.paidAmount || 0)) }}</td>
                    <td class="calc-desc-cell">{{ fee.calcDesc || '-' }}</td>
                  </tr>
                  <tr class="total-row">
                    <td colspan="3"><strong>合计</strong></td>
                    <td class="text-right amount-cell"><strong>¥ {{ formatMoney(totalFeeAmount) }}</strong></td>
                    <td class="text-right amount-cell"><strong>¥ {{ formatMoney(totalPaidAmount) }}</strong></td>
                    <td class="text-right amount-cell"><strong>¥ {{ formatMoney(totalFeeAmount - totalPaidAmount) }}</strong></td>
                    <td></td>
                  </tr>
                </tbody>
              </table>
              <el-empty v-if="feeList.length === 0" :description="t('merchant.billing.noFeeData')" :image-size="60" />
            </div>
          </div>
        </div>
      </div>

      <!-- 第三列 - 周期信息 -->
      <div class="column">
        <div class="card" style="height: 100%;">
          <div class="card-header">
            <span class="card-title">
              <Icon name="Calendar" :size="14" />
              周期信息
            </span>
          </div>
          <div class="card-body">
            <div class="period-info">
              <div class="period-item">
                <div class="icon-box">
                  <Icon name="CalendarDays" :size="14" />
                </div>
                <div class="content">
                  <div class="label">账单日期</div>
                  <div class="value">{{ bill?.billDate || '-' }}</div>
                </div>
              </div>
              <div class="period-item">
                <div class="icon-box">
                  <Icon name="Clock" :size="14" />
                </div>
                <div class="content">
                  <div class="label">到期日期</div>
                  <div class="value" :class="{ warning: bill?.overdueDays > 0 || isExpiring }">
                    {{ bill?.dueDate || '-' }}
                    <span v-if="bill?.overdueDays > 0" class="tag-danger">逾期{{ bill.overdueDays }}天</span>
                    <span v-else-if="isExpiring" class="tag-warning">即将到期</span>
                  </div>
                </div>
              </div>
              <div class="period-item">
                <div class="icon-box">
                  <Icon name="ArrowRight" :size="14" />
                </div>
                <div class="content">
                  <div class="label">账单周期</div>
                  <div class="value">{{ bill?.periodStart }} ~ {{ bill?.periodEnd }}</div>
                </div>
              </div>
            </div>

            <div class="remark-section">
              <div class="remark-label">备注信息</div>
              <div class="remark-content" :class="{ empty: !bill?.remark }">
                {{ bill?.remark || '暂无备注信息' }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <div class="footer-info">
          <span v-if="bill?.createTime">
            <Icon name="Clock" :size="12" />
            创建于 {{ bill.createTime }}
          </span>
        </div>
        <div class="footer-actions">
          <!-- 审批模式：显示审批按钮 -->
          <template v-if="isApprovalMode">
            <el-button type="primary" @click="handleOpenApproval">
              <Icon name="CheckCircle" :size="14" />
              审批
            </el-button>
          </template>
          <!-- 普通模式：显示打印和关闭按钮 -->
          <template v-else>
            <el-button @click="handlePrint">
              <Icon name="Printer" :size="14" />
              {{ t('merchant.billing.printSingle') }}
            </el-button>
          </template>
          <el-button @click="dialogVisible = false">{{ t('common.close') }}</el-button>
        </div>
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
  bill: { type: Object, default: null },
  // 审批模式
  mode: { type: String, default: 'view' }, // 'view' | 'approval'
  taskId: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:visible', 'add-fee', 'open-approval'])

const isApprovalMode = computed(() => props.mode === 'approval')

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

const feeLoading = ref(false)
const feeList = ref([])

// 计算费用总额
const totalFeeAmount = computed(() => {
  return feeList.value.reduce((sum, fee) => sum + Number(fee.actualAmount || 0), 0)
})

const totalPaidAmount = computed(() => {
  return feeList.value.reduce((sum, fee) => sum + Number(fee.paidAmount || 0), 0)
})

// 是否即将到期（3天内）
const isExpiring = computed(() => {
  if (!props.bill?.dueDate) return false
  const dueDate = new Date(props.bill.dueDate)
  const now = new Date()
  const diffDays = Math.ceil((dueDate - now) / (1000 * 60 * 60 * 24))
  return diffDays > 0 && diffDays <= 3
})

// 加载费用明细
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
  if (amount === null || amount === undefined) return '0.00'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const getStatusType = (status) => {
  const types = {
    PLAN: '',
    PENDING: 'info',
    REVIEWING: 'warning',
    CONFIRMED: 'success',
    PARTIAL: 'warning',
    PAID: 'success',
    OVERDUE: 'danger'
  }
  return types[status] ?? 'info'
}

const getStatusLabel = (status) => {
  const keyMap = {
    PLAN: 'merchant.billing.statusPlan',
    PENDING: 'merchant.billing.statusPending',
    REVIEWING: 'merchant.billing.statusReviewing',
    CONFIRMED: 'merchant.billing.statusConfirmed',
    PAID: 'merchant.billing.statusPaid',
    PARTIAL: 'merchant.billing.statusPartial',
    OVERDUE: 'merchant.billing.statusOverdue'
  }
  return keyMap[status] ? t(keyMap[status]) : status || '-'
}

const getFeeCategory = (name) => {
  const categoryMap = {
    '租金': '租金', '物业': '物业管理', '管理费': '物业管理',
    '水电': '水电空调', '空调': '水电空调', '取暖': '水电空调',
    '推广': '推广费', '广告': '推广费', 'POS': '其他费用',
    '押金': '保证金', '停车': '其他费用', '仓库': '其他费用'
  }
  for (const [keyword, group] of Object.entries(categoryMap)) {
    if (name.includes(keyword)) return group
  }
  return '其他费用'
}

const getFeeSourceLabel = (source) => {
  const keyMap = {
    CONTRACT: 'merchant.billing.feeSourceContract',
    MANUAL: 'merchant.billing.feeSourceManual',
    PLAN: 'merchant.billing.feeSourcePlan'
  }
  return keyMap[source] ? t(keyMap[source]) : source || '-'
}

// 打开审批弹窗
const handleOpenApproval = () => {
  emit('open-approval', {
    taskId: props.taskId,
    bill: props.bill
  })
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
    padding: 16px 20px;
    max-height: 65vh;
    overflow-y: auto;
  }

  .el-dialog__footer {
    padding: 12px 20px;
    border-top: 1px solid var(--border-base);
    background: var(--bg-section);
  }
}
</style>

<style lang="scss" scoped>
/* 三列布局 */
.three-column-layout {
  display: grid;
  grid-template-columns: 1fr 1.1fr 0.9fr;
  gap: 16px;
}

/* 通用卡片 */
.card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: var(--bg-section);
  border-bottom: 1px solid var(--border-base);
}

.card-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.card-body {
  padding: 14px;
}

/* 信息列表 */
.info-list {
  display: flex;
  flex-direction: column;
}

.info-item {
  display: flex;
  align-items: flex-start;
  padding: 8px 0;
  border-bottom: 1px dashed var(--border-light);

  &:last-child {
    border-bottom: none;
  }
}

.info-label {
  width: 64px;
  flex-shrink: 0;
  font-size: 12px;
  color: var(--text-secondary);
}

.info-value {
  flex: 1;
  font-size: 13px;
  color: var(--text-primary);

  &.highlight {
    font-weight: 600;
    color: var(--primary);
  }
}

/* 金额概览 */
.amount-overview {
  margin-bottom: 14px;
}

.amount-main {
  display: flex;
  flex-direction: column;
  padding: 14px;
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-light) 100%);
  border-radius: var(--radius-base);
  color: white;
  margin-bottom: 10px;

  .amount-label {
    font-size: 12px;
    opacity: 0.85;
  }

  .amount-value {
    font-family: var(--font-family-number);
    font-size: 22px;
    font-weight: 700;

    small {
      font-size: 14px;
      font-weight: 400;
      opacity: 0.8;
    }
  }
}

.amount-sub {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.amount-sub-item {
  padding: 10px 8px;
  background: var(--bg-section);
  border-radius: var(--radius-base);
  text-align: center;

  .label {
    font-size: 11px;
    color: var(--text-secondary);
    margin-bottom: 2px;
  }

  .value {
    font-family: var(--font-family-number);
    font-size: 13px;
    font-weight: 600;
    color: var(--text-primary);

    &.success { color: var(--success); }
    &.warning { color: var(--warning); }
    &.danger { color: var(--danger); }
  }
}

/* 费用明细表格 */
.fee-table-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 500;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.fee-table-wrapper {
  border: 1px solid var(--border-light);
  border-radius: var(--radius-base);
  overflow: hidden;
}

.fee-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  border: 1px solid var(--border-light);

  th, td {
    padding: 8px 10px;
    text-align: left;
    border-bottom: 1px solid var(--border-light);
    border-right: 1px solid var(--border-light);
  }

  th:last-child, td:last-child {
    border-right: none;
  }

  th {
    background: var(--bg-section);
    font-weight: 500;
    color: var(--text-secondary);
    font-size: 11px;
  }

  td {
    color: var(--text-primary);
  }

  tr:last-child td {
    border-bottom: none;
  }

  .text-right { text-align: right; }
  .text-center { text-align: center; }

  .amount-cell {
    font-family: var(--font-family-number);
    font-weight: 500;
    &.success { color: var(--success); }
    &.danger { color: var(--danger); }
  }

  .calc-desc-cell {
    font-size: 11px;
    color: var(--text-secondary);
  }

  .fee-code-cell {
    font-size: 11px;
    color: var(--text-secondary);
    font-family: var(--font-family-number);
  }

  .total-row {
    background: var(--primary-alpha);

    td {
      font-weight: 600;
      color: var(--primary);
    }
  }
}

/* 周期信息 */
.period-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 14px;
}

.period-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  background: var(--bg-section);
  border-radius: var(--radius-base);

  .icon-box {
    width: 32px;
    height: 32px;
    background: var(--primary-alpha);
    border-radius: var(--radius-sm);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--primary);
  }

  .content {
    flex: 1;

    .label {
      font-size: 11px;
      color: var(--text-secondary);
      margin-bottom: 2px;
    }

    .value {
      font-size: 13px;
      font-weight: 500;
      color: var(--text-primary);

      &.warning {
        color: var(--warning);
      }
    }
  }
}

.tag-danger {
  display: inline-block;
  margin-left: 6px;
  padding: 1px 6px;
  font-size: 10px;
  background: rgba(197, 48, 48, 0.1);
  color: var(--danger);
  border-radius: 3px;
}

.tag-warning {
  display: inline-block;
  margin-left: 6px;
  padding: 1px 6px;
  font-size: 10px;
  background: rgba(212, 132, 10, 0.1);
  color: var(--warning);
  border-radius: 3px;
}

/* 备注区域 */
.remark-section {
  padding-top: 12px;
  border-top: 1px dashed var(--border-light);
}

.remark-label {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.remark-content {
  font-size: 13px;
  color: var(--text-primary);
  line-height: 1.6;
  padding: 10px 12px;
  background: var(--bg-section);
  border-radius: var(--radius-base);
  min-height: 50px;

  &.empty {
    color: var(--text-placeholder);
    font-style: italic;
  }
}

/* 底部 */
.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.footer-info {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 12px;
  color: var(--text-secondary);

  span {
    display: flex;
    align-items: center;
    gap: 4px;
  }
}

.footer-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 响应式 */
@media (max-width: 900px) {
  .three-column-layout {
    grid-template-columns: 1fr 1fr;
  }

  .column:last-child {
    grid-column: span 2;
  }
}

@media (max-width: 600px) {
  .three-column-layout {
    grid-template-columns: 1fr;
  }

  .column:last-child {
    grid-column: span 1;
  }

  .amount-sub {
    grid-template-columns: 1fr;
  }
}
</style>
